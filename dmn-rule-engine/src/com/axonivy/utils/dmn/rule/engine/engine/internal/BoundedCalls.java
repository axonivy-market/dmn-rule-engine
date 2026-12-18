package com.axonivy.utils.dmn.rule.engine.engine.internal;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.commons.lang3.StringUtils;

import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException.ErrorCode;

import ch.ivyteam.ivy.environment.Ivy;

/** KIE ignores the interrupt, so a call that timed out keeps its worker until it ends: the workers are bounded. */
public final class BoundedCalls {

  private interface Errors {
    String TIMEOUT = "The DMN engine did not answer within %d ms.";
    String NO_WORKER = "The DMN engine is busy: no worker was free within %d ms.";
    String ABORTED = "The call to the DMN engine was aborted.";
    String FAILED = "The DMN engine failed: %s";
    String BUSY = "The DMN engine is busy: too many calls are waiting.";
    String HELD = "The DMN engine is busy: calls that timed out still hold all %d workers.";
  }

  private static final String HELD_LOG =
      "A call to the DMN engine timed out. Calls that timed out hold %d of %d workers.";

  private enum State {
    WAITING, RUNNING, LEFT_RUNNING, ENDED
  }

  private final int workers;
  private final ThreadPoolExecutor pool;
  private final AtomicInteger heldWorkers = new AtomicInteger();
  private final ThreadLocal<Boolean> onWorker = new ThreadLocal<>();

  public BoundedCalls(int workers, int waitingCalls) {
    this.workers = workers;
    var threads = Thread.ofPlatform()
        .name("rule-engine-dmn-", 1)
        .daemon()
        .inheritInheritableThreadLocals(false)
        .factory();
    var queue = new ArrayBlockingQueue<Runnable>(waitingCalls);
    pool = new ThreadPoolExecutor(workers, workers, 1, TimeUnit.MINUTES, queue, threads);
    // a worker without a call for a minute ends
    pool.allowCoreThreadTimeOut(true);
  }

  public <T> T call(Callable<T> call, long timeoutMillis) {
    if (Thread.currentThread().isInterrupted()) {
      throw new RuleEngineException(Errors.ABORTED);
    }
    if (onWorker.get() != null) {
      return callOnThisWorker(call);
    }
    if (heldWorkers.get() >= workers) {
      throw new RuleEngineException(Errors.HELD.formatted(workers));
    }
    var tracked = new Tracked<>(call);
    var task = new FutureTask<>(tracked);
    try {
      pool.execute(task);
    } catch (RejectedExecutionException ex) {
      throw new RuleEngineException(Errors.BUSY, ex);
    }
    try {
      return task.get(timeoutMillis, TimeUnit.MILLISECONDS);
    } catch (TimeoutException ex) {
      State left = leave(task, tracked);
      if (left == State.WAITING) {
        throw new RuleEngineException(ErrorCode.TIMEOUT, Errors.NO_WORKER.formatted(timeoutMillis), ex);
      }
      if (left == State.RUNNING) {
        warn(HELD_LOG.formatted(heldWorkers.get(), workers));
      }
      throw new RuleEngineException(ErrorCode.TIMEOUT, Errors.TIMEOUT.formatted(timeoutMillis), ex);
    } catch (InterruptedException ex) {
      leave(task, tracked);
      Thread.currentThread().interrupt();
      throw new RuleEngineException(Errors.ABORTED, ex);
    } catch (ExecutionException ex) {
      throw failed(ex.getCause());
    }
  }

  /** A second worker would wait for this one, and with every worker in such a call no worker is left to run it. */
  private static <T> T callOnThisWorker(Callable<T> call) {
    try {
      return call.call();
    } catch (Exception ex) {
      throw failed(ex);
    }
  }

  /** A cancelled call would keep its place in the queue until a worker takes it. */
  private State leave(FutureTask<?> task, Tracked<?> tracked) {
    task.cancel(true);
    pool.remove(task);
    return tracked.leave();
  }

  private static RuleEngineException failed(Throwable cause) {
    if (cause instanceof RuleEngineException known) {
      return known;
    }
    var reason = StringUtils.defaultIfBlank(cause.getMessage(), cause.toString());
    return new RuleEngineException(Errors.FAILED.formatted(reason), cause);
  }

  private static void warn(String message) {
    try {
      Ivy.log().warn(message);
    } catch (RuntimeException ex) {
      // no Ivy log outside of a request
    }
  }

  /** Counts its worker as held from the moment the caller leaves until the call ends. */
  private final class Tracked<T> implements Callable<T> {

    private final Callable<T> call;
    private final AtomicReference<State> state = new AtomicReference<>(State.WAITING);

    private Tracked(Callable<T> call) {
      this.call = call;
    }

    @Override
    public T call() throws Exception {
      boolean callerLeft = !state.compareAndSet(State.WAITING, State.RUNNING);
      if (callerLeft) {
        return null;
      }
      onWorker.set(Boolean.TRUE);
      try {
        return call.call();
      } finally {
        onWorker.remove();
        if (state.getAndSet(State.ENDED) == State.LEFT_RUNNING) {
          heldWorkers.decrementAndGet();
        }
      }
    }

    /** @return the state in which the caller left the call */
    private State leave() {
      if (state.compareAndSet(State.WAITING, State.ENDED)) {
        return State.WAITING;
      }
      if (state.compareAndSet(State.RUNNING, State.LEFT_RUNNING)) {
        heldWorkers.incrementAndGet();
        return State.RUNNING;
      }
      return State.ENDED;
    }
  }
}
