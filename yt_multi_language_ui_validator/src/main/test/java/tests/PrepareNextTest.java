package main.test.java.tests;

import java.util.concurrent.atomic.AtomicInteger;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import main.java.yt_multi_lang_ui_validator.utilities.LoopGuard;

/**
 * Offline checks (no browser) of LoopGuard.prepareNext: a failure while getting the page ready for the NEXT item is
 * logged and recovered once, never thrown, and never counted against the item that already passed.
 * The LoopGuard constructor and the screenshot call need no browser: with no driver the picture is skipped
 * (the screenshot code only logs and returns null), so nothing here opens Chrome.
 * Run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class PrepareNextTest {

	@Test
	public void stepOkRecoveryNotCalled() {
		LoopGuard guard = new LoopGuard(new SoftAssert());
		AtomicInteger recoveries = new AtomicInteger();
		guard.prepareNext("Deutsch", () -> { }, recoveries::incrementAndGet);
		Assert.assertEquals(recoveries.get(), 0);
	}

	@Test
	public void stepThrowsRecoveryRunsOnceAndNothingEscapes() {
		LoopGuard guard = new LoopGuard(new SoftAssert());
		AtomicInteger recoveries = new AtomicInteger();
		guard.prepareNext("Deutsch", () -> { throw new IllegalStateException("list did not open"); }, recoveries::incrementAndGet);
		Assert.assertEquals(recoveries.get(), 1);
		Assert.assertFalse(guard.shouldStop());
	}

	@Test
	public void recoveryThrowsToo_stillNothingEscapes() {
		LoopGuard guard = new LoopGuard(new SoftAssert());
		guard.prepareNext("Deutsch", () -> { throw new IllegalStateException("list did not open"); },
				() -> { throw new IllegalStateException("recovery failed"); });
		Assert.assertFalse(guard.shouldStop());
	}

	@Test
	public void countersAreNotTouched_nextFailureStillGetsItsOwnRetry() {
		SoftAssert softAssert = new SoftAssert();
		LoopGuard guard = new LoopGuard(softAssert);
		guard.passed("Deutsch");
		// many failed preparations must not count as failures (5 in a row would stop the loop)
		for (int i = 0; i < 10; i++) {
			guard.prepareNext("Deutsch", () -> { throw new IllegalStateException("list did not open"); }, () -> { });
		}
		Assert.assertFalse(guard.shouldStop());
		Assert.assertEquals(guard.attempt(), 1, "the next item must start as a first try");
		// the next item fails: first failure = run it again, second = recorded as failed, under its own name
		Assert.assertTrue(guard.retryAfterFailure("Francais", new IllegalStateException("boom"), () -> { }));
		Assert.assertFalse(guard.retryAfterFailure("Francais", new IllegalStateException("boom"), () -> { }));
		Assert.assertFalse(guard.shouldStop());
		Assert.assertThrows(AssertionError.class, softAssert::assertAll);
	}
}
