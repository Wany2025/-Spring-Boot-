package com.example.kb;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAsync
@EnableScheduling
@EnableCaching
@ConfigurationPropertiesScan
@MapperScan("com.example.kb.mapper")
@SpringBootApplication
public class KnowledgeBaseApplication {

    public static void main(String[] args) {
        SpringApplication.run(KnowledgeBaseApplication.class, args);
        System.out.println("\n" +
                "  __  __           _                    _  ____            _     \n" +
                " |  \\/  | ___   __| | ___   __ _  ___  | || __ )  __ _ ___| |__  \n" +
                " | |\\/| |/ _ \\ / _` |/ _ \\ / _` |/ _ \\ | ||  _ \\ / _` / __| '_ \\ \n" +
                " | |  | | (_) | (_| | (_) | (_| |  __/ | || |_) | (_| \\__ \\ | | |\n" +
                " |_|  |_|\\___/ \\__,_|\\___/ \\__, |\\___| |_||____/ \\__,_|___/_| |_|\n" +
                "                           |___/                                  \n" +
                "  企业智能知识库系统 MVP 启动成功! \n");
    }
}
