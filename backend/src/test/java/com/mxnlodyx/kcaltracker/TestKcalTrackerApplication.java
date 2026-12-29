package com.mxnlodyx.kcaltracker;

import org.springframework.boot.SpringApplication;

public class TestKcalTrackerApplication {

	public static void main(String[] args) {
		SpringApplication.from(KcalTrackerApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
