package main.test.java.retry;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.testng.IRetryAnalyzer; 
import org.testng.ITestResult;

import main.java.yt_multi_lang_ui_validator.logger.LoggerUtility;
import main.java.yt_multi_lang_ui_validator.utilities.Canary;


public class RetryFailedTest implements IRetryAnalyzer {

    private int retryCount = 0;
    private static final int maxRetryCount = 1; // Retry only once
    private static final  Logger log=LoggerUtility.getLogger(RetryFailedTest.class);
    
    @Override
    public boolean retry(ITestResult result) {
        if (Canary.isCanary()) {
            log.info("[{}] Canary mode: test retry is off, a retried failure must not turn into a pass", ThreadContext.get("testName"));
            return false;
        }

        Throwable cause = result.getThrowable();

        if (retryCount < maxRetryCount && isRetryable(cause)) {
            retryCount++;
            System.out.println("Retrying test: " + result.getName() + " due to " + cause);
            log.warn("[{}] Retrying test '{}' (attempt {}) due to: {}", 
                    ThreadContext.get("testName"), result.getName(), retryCount, cause != null ? cause.getMessage() : "Unknown error");
          
            return true;
        }
        
        log.info("[{}] Not retrying test '{}'. Retry count: {}, Cause: {}", 
                ThreadContext.get("testName"), result.getName(), retryCount, cause != null ? cause.getMessage() : "None");
        
        return false;
    }

    /** A failed assertion is never retried (a wrong text must not turn green on a second try); anything else, or no cause at all, is. */
    private static boolean isRetryable(Throwable cause) {
        return !(cause instanceof AssertionError);
    }
}

