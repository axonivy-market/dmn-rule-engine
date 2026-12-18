package com.axonivy.utils.dmn.rule.engine.engine.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException.ErrorCode;

import ch.ivyteam.ivy.environment.IvyTest;

@IvyTest
@Timeout(30)
class TestBoundedCalls {

  private static final int ONE_WORKER = 1;
  private static final int ONE_WAITING_CALL = 1;
  private static final long SOON = 200;
  private static final long LATE = 20_000;

  private final BoundedCalls calls = new BoundedCalls(ONE_WORKER, ONE_WAITING_CALL);
  private final CountDownLatch running = new CountDownLatch(1);
  private final CountDownLatch end = new CountDownLatch(1);

  @AfterEach
  void endTheCall() {
    end.countDown();
  }

  @Test
  void timedOutCall_holdsItsWorkerUntilItEnds() throws Exception {
    assertThatThrownBy(() -> calls.call(this::untilTheEnd, SOON))
        .isInstanceOfSatisfying(RuleEngineException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.TIMEOUT))
        .hasMessageContaining("did not answer within 200 ms");
    assertThatThrownBy(() -> calls.call(() -> "next", LATE))
        .isExactlyInstanceOf(RuleEngineException.class)
        .hasMessageContaining("calls that timed out still hold all 1 workers");

    end.countDown();

    assertThat(whenTheWorkerIsFree(() -> calls.call(() -> "next", LATE))).isEqualTo("next");
  }

  @Test
  void waitingCallThatTimesOut_leavesTheQueue() throws Exception {
    var first = start(() -> calls.call(this::untilTheEnd, LATE));
    running.await();

    assertThatThrownBy(() -> calls.call(() -> "second", SOON))
        .isInstanceOfSatisfying(RuleEngineException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.TIMEOUT))
        .hasMessageContaining("no worker was free within 200 ms");
    assertThatThrownBy(() -> calls.call(() -> "third", SOON))
        .isInstanceOfSatisfying(RuleEngineException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.TIMEOUT))
        .hasMessageContaining("no worker was free within 200 ms");

    end.countDown();
    first.join();
  }

  @Test
  void callBeyondTheWaitingCalls_failsAtOnce() throws Exception {
    var first = start(() -> calls.call(this::untilTheEnd, LATE));
    running.await();
    var second = start(() -> calls.call(() -> "second", LATE));
    awaitWaiting(second);

    assertThatThrownBy(() -> calls.call(() -> "third", LATE))
        .isExactlyInstanceOf(RuleEngineException.class)
        .hasMessageContaining("too many calls are waiting");

    end.countDown();
    first.join();
    second.join();
  }

  @Test
  void callFromAWorker_runsOnThatWorker() {
    var workers = calls.call(() -> {
      var outer = Thread.currentThread();
      var inner = calls.call(Thread::currentThread, SOON);
      return List.of(outer, inner);
    }, LATE);

    assertThat(workers.get(0)).isSameAs(workers.get(1));
  }

  @Test
  void interruptedCaller_isRefusedBeforeItsCallRuns() {
    var ran = new AtomicBoolean();
    Thread.currentThread().interrupt();
    try {
      assertThatThrownBy(() -> calls.call(() -> ran.getAndSet(true), LATE))
          .isExactlyInstanceOf(RuleEngineException.class)
          .hasMessageContaining("aborted");
      assertThat(Thread.currentThread().isInterrupted()).isTrue();
    } finally {
      Thread.interrupted();
    }
    assertThat(ran).isFalse();
  }

  @Test
  void callerInterruptedWhileItWaits_isAborted() throws Exception {
    var failure = new AtomicReference<RuntimeException>();
    var stillInterrupted = new AtomicBoolean();
    var caller = start(() -> {
      try {
        calls.call(this::untilTheEnd, LATE);
      } catch (RuntimeException ex) {
        failure.set(ex);
        stillInterrupted.set(Thread.currentThread().isInterrupted());
      }
    });
    running.await();

    caller.interrupt();
    caller.join();

    assertThat(failure.get()).isExactlyInstanceOf(RuleEngineException.class).hasMessageContaining("aborted");
    assertThat(stillInterrupted).isTrue();
  }

  /** Like KIE, it ignores the interrupt. */
  private String untilTheEnd() {
    running.countDown();
    while (end.getCount() > 0) {
      try {
        end.await();
      } catch (InterruptedException ex) {
        // goes on
      }
    }
    return "ended";
  }

  /** A worker is held until a moment after its call ends. */
  private static <T> T whenTheWorkerIsFree(Callable<T> call) throws Exception {
    while (true) {
      try {
        return call.call();
      } catch (RuleEngineException busy) {
        Thread.onSpinWait();
      }
    }
  }

  private static Thread start(Runnable caller) {
    return Thread.ofPlatform().daemon().start(caller);
  }

  private static void awaitWaiting(Thread caller) {
    while (caller.getState() != Thread.State.TIMED_WAITING) {
      Thread.onSpinWait();
    }
  }
}
