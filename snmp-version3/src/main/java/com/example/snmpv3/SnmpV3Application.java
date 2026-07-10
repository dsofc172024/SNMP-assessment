package com.example.snmpv3;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import org.snmp4j.log.ConsoleLogFactory;
import org.snmp4j.log.LogFactory;
import org.snmp4j.log.LogLevel;

@SpringBootApplication
public class SnmpV3Application {
	static {
        LogFactory.setLogFactory(new ConsoleLogFactory());
        LogFactory.getLogFactory().getRootLogger().setLogLevel(LogLevel.DEBUG);
    }

	
    public static void main(String[] args) {
        SpringApplication.run(SnmpV3Application.class, args);
    }
}
