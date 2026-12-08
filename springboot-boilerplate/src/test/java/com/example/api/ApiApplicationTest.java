package com.example.api;

import com.example.api.support.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("local")
class ApiApplicationTest extends IntegrationTestSupport {

  @Test
  void contextLoads() {
  }
}
