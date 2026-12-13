package com.pecacm.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlite:target/test-certificate.db",
        "spring.datasource.driver-class-name=org.sqlite.JDBC",
        "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.mail.username=test@example.com",
        "spring.mail.password=test-password",
        "spring.sql.init.mode=never"
})
class BackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
