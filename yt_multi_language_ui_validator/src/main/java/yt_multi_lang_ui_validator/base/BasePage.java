package main.java.yt_multi_lang_ui_validator.base;

import java.time.Duration;

import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import main.java.yt_multi_lang_ui_validator.config.ConfigManager;
import main.java.yt_multi_lang_ui_validator.driverManager.DriverManager;
import main.java.yt_multi_lang_ui_validator.logger.LoggerUtility;



public class BasePage {

	private static final Logger log = LoggerUtility.getLogger(BasePage.class);

	protected WebDriver driver;
	protected WebDriverWait wait;
	
	 public BasePage() {
	
	        this.driver = DriverManager.getDriver();
	        if (driver == null) {
	            throw new IllegalStateException("WebDriver not initialized!");
	        }
	        
	        int waitDuration= ConfigManager.getInt("explicit.wait", 10);
	        log.info("Explicit wait in the base page: {} s", waitDuration);
	        this.wait = new WebDriverWait(driver, Duration.ofSeconds(waitDuration));
	    }

}
