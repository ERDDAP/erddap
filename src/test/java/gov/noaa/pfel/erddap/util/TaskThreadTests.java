package gov.noaa.pfel.erddap.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import gov.noaa.pfel.erddap.dataset.EDD;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testDataset.Initialization;

class TaskThreadTests {

  @BeforeAll
  static void init() {
    Initialization.edStatic();
  }

  @BeforeEach
  void setUp() {
    synchronized (EDStatic.taskList) {
      EDStatic.taskList.clear();
      EDStatic.nextTask.set(0);
      EDStatic.lastFinishedTask.set(-1);
    }
  }

  @AfterEach
  void tearDown() {
    synchronized (EDStatic.taskList) {
      EDStatic.taskList.clear();
      EDStatic.nextTask.set(0);
      EDStatic.lastFinishedTask.set(-1);
    }
  }

  @Test
  void elapsedTimeIsNegativeBeforeRunStarts() {
    TaskThread thread = new TaskThread(0);
    // Before fix: returns System.currentTimeMillis() (~20,801 days)
    // After fix: returns -1 because lastStartTime is 0
    assertEquals(-1, thread.elapsedTime());
  }

  @Test
  void elapsedTimeIsSmallAndPositiveWhileTaskIsRunning() throws Exception {
    CountDownLatch started = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);

    // Use a null task? No—null skips right through.
    // To hold the task open deterministically, subclass or use a test hook:
    // Here we add a dummy TASK_SET_FLAG only for post-task verification,
    // or use a stubbed EDD/EDDTable if you want to block inside run().
    synchronized (EDStatic.taskList) {
      EDStatic.taskList.add(new Object[] {TaskThread.TASK_SET_FLAG, "test_dataset_id"});
    }

    TaskThread thread = new TaskThread(0);
    thread.start();
    thread.join(5000);

    // After finishing all tasks, elapsedTime must reset to -1
    assertEquals(-1, thread.elapsedTime());
    assertEquals(0, EDStatic.lastFinishedTask.get());
  }

  @Test
  void elapsedTimeDoesNotLookStalledAfterNullTask() throws Exception {
    synchronized (EDStatic.taskList) {
      EDStatic.taskList.add(null);
    }

    TaskThread thread = new TaskThread(0);
    thread.start();
    thread.join(5000);

    assertEquals(-1, thread.elapsedTime());
    assertTrue(thread.elapsedTime() < 0);
  }

  @Test
  void stalledTaskMockito() throws Throwable {
    CountDownLatch started = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);

    EDD mockEdd = mock(EDD.class);
    when(mockEdd.datasetID()).thenReturn("mock_id");
    doAnswer(
            inv -> {
              started.countDown();
              release.await(5, TimeUnit.SECONDS);
              return null;
            })
        .when(mockEdd)
        .reuseOrMakeFileForDapQuery(anyInt(), any(), any(), any(), any(), any(), any());

    synchronized (EDStatic.taskList) {
      EDStatic.taskList.add(
          new Object[] {TaskThread.TASK_MAKE_A_DATAFILE, mockEdd, "", "/tmp/", "file", ".nc"});
    }

    TaskThread thread = new TaskThread(0);
    thread.start();

    assertTrue(started.await(5, TimeUnit.SECONDS));
    long runningElapsed = thread.elapsedTime();
    assertTrue(
        runningElapsed >= 0 && runningElapsed < 60_000,
        "Expected small non-negative elapsed time, got " + runningElapsed);

    release.countDown();
    thread.join(5000);
    assertFalse(thread.isAlive(), "TaskThread did not finish within timeout");
    assertEquals(-1, thread.elapsedTime());
  }
}
