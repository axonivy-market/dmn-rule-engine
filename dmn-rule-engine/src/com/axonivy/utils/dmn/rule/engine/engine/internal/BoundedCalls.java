package com.axonivy.utils.dmn.rule.engine.engine.internal;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.apache.commons.lang3.StringUtils;

import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException.ErrorCode;

/** KIE ignores the interrupt, so a call that timed out keeps its worker until it ends: the workers are bounded. */
public final class BoundedCalls {

  private interface Errors {
    String TIMEOUT = "The DMN engine did not answer within %d ms.";
    String ABORTED = "The call to the DMN engine was aborted.";
    String FAILED = "The DMN engine failed: %s";
    String BUSY = "The DMN engine is busy: too many calls are waiting.";
  }

  private static final String WORKER_NAME = "rule-engine-dmn-";

  private final ThreadPoolExecutor pool;
  private final ThreadLocal<Boolean> onWorker = new ThreadLocal<>();

  public BoundedCalls(int workers, int waitingCalls) {
    var threads = Thread.ofPlatform()
        .name(WORKER_NAME, 1)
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
    var task = new FutureTask<>(markedAsWorker(call));
    try {
      pool.execute(task);
    } catch (RejectedExecutionException ex) {
      throw new RuleEngineException(Errors.BUSY, ex);
    }
    try {
      return task.get(timeoutMillis, TimeUnit.MILLISECONDS);
    } catch (TimeoutException ex) {
      cancel(task);
      throw new RuleEngineException(ErrorCode.TIMEOUT, Errors.TIMEOUT.formatted(timeoutMillis), ex);
    } catch (InterruptedException ex) {
      cancel(task);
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

  private <T> Callable<T> markedAsWorker(Callable<T> call) {
    return () -> {
      onWorker.set(Boolean.TRUE);
      try {
        return call.call();
      } finally {
        onWorker.remove();
      }
    };
  }

  /** A cancelled call would keep its place in the queue until a worker takes it. */
  private void cancel(FutureTask<?> task) {
    task.cancel(true);
    pool.remove(task);
  }

  private static RuleEngineException failed(Throwable cause) {
    if (cause instanceof RuleEngineException known) {
      return known;
    }
    var reason = StringUtils.defaultIfBlank(cause.getMessage(), cause.toString());
    return new RuleEngineException(Errors.FAILED.formatted(reason), cause);
  }
}
