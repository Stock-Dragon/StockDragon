package com.stockdragon.modules.task.integration;

import com.stockdragon.modules.auth.config.AuthConfig;
import com.stockdragon.modules.task.config.TaskConfig;
import com.stockdragon.modules.task.handler.TaskContext;
import com.stockdragon.modules.task.handler.TaskHandler;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.Instant;

@SpringBootApplication
@Import({AuthConfig.class, TaskConfig.class})
public class TaskTestApplication {

    static final String SUCCESS_TASK = "test-success";
    static final String FAILURE_TASK = "test-failure";
    static final String BLOCKING_TASK = "test-blocking";

    private static final Duration BLOCKING_TIMEOUT = Duration.ofSeconds(10);

    @Bean
    TaskHandler successTaskHandler() {
        return new TestTaskHandler(SUCCESS_TASK, context -> {
            context.log("hello");
            context.reportProgress(1, 1);
        });
    }

    @Bean
    TaskHandler failureTaskHandler() {
        return new TestTaskHandler(FAILURE_TASK, context -> {
            throw new IllegalStateException("boom");
        });
    }

    @Bean
    TaskHandler blockingTaskHandler() {
        return new TestTaskHandler(BLOCKING_TASK, context -> {
            Instant deadline = Instant.now().plus(BLOCKING_TIMEOUT);
            while (!context.isCancellationRequested()) {
                if (Instant.now().isAfter(deadline)) {
                    throw new IllegalStateException("Not cancelled in time");
                }
                Thread.sleep(20);
            }
        });
    }

    @FunctionalInterface
    interface TaskBody {
        void run(TaskContext context) throws Exception;
    }

    record TestTaskHandler(String key, TaskBody body) implements TaskHandler {

        @Override
        public String getKey() {
            return key;
        }

        @Override
        public String getName() {
            return key;
        }

        @Override
        public String getDescription() {
            return key + " description";
        }

        @Override
        public void execute(TaskContext context) throws Exception {
            body.run(context);
        }
    }
}
