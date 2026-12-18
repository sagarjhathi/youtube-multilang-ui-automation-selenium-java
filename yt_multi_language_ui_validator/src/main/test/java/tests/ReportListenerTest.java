package main.test.java.tests;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.logging.log4j.ThreadContext;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import main.java.yt_multi_lang_ui_validator.pathManager.PathManager;
import main.java.yt_multi_lang_ui_validator.reporting.ReportManager;
import main.java.yt_multi_lang_ui_validator.reporting.TestListenerUpdated;

/**
 * Offline checks (no browser) of the report listener for results that arrive WITHOUT onTestStart (a failed
 * @BeforeMethod) or without a throwable (a skip). Neither may throw inside the listener, and the report entry must carry
 * the same test name the rest of the run uses.
 * The report is written to a temporary folder, never to a run_ folder of the project.
 * Run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class ReportListenerTest {

	private Path tempRun;
	private String previousRunFolder;

	@BeforeClass
	public void startReportInATempFolder() throws Exception {
		previousRunFolder = PathManager.getRunFolder();
		tempRun = Files.createTempDirectory("listener-test-run");
		PathManager.setRunFolderPath(tempRun.toString());
		ReportManager.initReport();
	}

	@AfterClass(alwaysRun = true)
	public void restoreAndClean() {
		PathManager.setRunFolderPath(previousRunFolder);
		ThreadContext.remove("testName");
		ReportManager.clearTest();
		deleteRecursively(tempRun.toFile());
	}

	private static void deleteRecursively(File file) {
		File[] children = file.listFiles();
		if (children != null) {
			for (File child : children) {
				deleteRecursively(child);
			}
		}
		file.delete();
	}

	private static ITestResult resultWith(String name, Throwable throwable) {
		return (ITestResult) Proxy.newProxyInstance(ITestResult.class.getClassLoader(), new Class<?>[] { ITestResult.class },
				(proxy, method, args) -> {
					switch (method.getName()) {
					case "getName":
						return name;
					case "getThrowable":
						return throwable;
					default:
						throw new UnsupportedOperationException("the listener should not call " + method.getName());
					}
				});
	}

	private String reportText() throws Exception {
		ReportManager.flush();
		return Files.readString(Path.of(PathManager.getReportFilePath()));
	}

	@Test
	public void skippedResultWithoutAThrowableDoesNotThrow() throws Exception {
		ThreadContext.remove("testName");
		new TestListenerUpdated().onTestSkipped(resultWith("skipNoThrowable", null));
		Assert.assertTrue(reportText().contains("skipNoThrowable"), "the skipped test is in the report");
		Assert.assertNull(ReportManager.getTest(), "the entry is forgotten after the result");
	}

	@Test
	public void failedBeforeMethodUsesTheRunTestNameWhenThereIsOne() throws Exception {
		// onTestStart did not run (no entry), but BaseTest already put the run's test name into the context
		ThreadContext.put("testName", "verifyingX_10-00-00");
		new TestListenerUpdated().onTestFailure(resultWith("verifyingX", new RuntimeException("browser did not start")));
		Assert.assertTrue(reportText().contains("verifyingX_10-00-00"), "same name as onTestStart would use");
	}

	@Test
	public void failedBeforeMethodFallsBackToTheMethodName() throws Exception {
		ThreadContext.remove("testName");
		new TestListenerUpdated().onTestFailure(resultWith("verifyingNoContext", new RuntimeException("browser did not start")));
		Assert.assertTrue(reportText().contains("verifyingNoContext"));
	}
}
