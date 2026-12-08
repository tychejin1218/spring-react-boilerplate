package com.example.api.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

/**
 * MySQL, Redis 컨테이너를 띄우는 통합 테스트 베이스 클래스
 *
 * <p>{@code @SpringBootTest} 테스트는 이 클래스를 상속한다. 컨테이너는 JVM 당 한 번만 띄워
 * 모든 하위 테스트가 공유하고, JVM 이 끝날 때 Testcontainers 가 정리한다. Docker 가 필요하다.
 *
 * <p>스키마와 시드 데이터는 docker compose 와 같은 {@code docker/init.sql} 로 만든다.
 * 계정은 {@code datasource-local.yml} 과 같게 맞추고, 접속 주소만 컨테이너 주소로 덮어쓴다.
 */
@SuppressWarnings({"PMD.AbstractClassWithoutAbstractMethod", "resource"})
public abstract class IntegrationTestSupport {

  private static final int MYSQL_PORT = 3306;
  private static final int REDIS_PORT = 6379;
  private static final String JDBC_URL_FORMAT =
      "jdbc:mysql://%s:%d/boilerplate_db?serverTimezone=UTC&characterEncoding=UTF-8";

  // 프로젝트가 AWS JDBC Wrapper 드라이버를 쓰므로, JDBC 드라이버로 기동을 확인하는 MySQLContainer 대신
  // GenericContainer 를 쓰고 로그로 기동 완료를 기다린다
  private static final GenericContainer<?> MYSQL = new GenericContainer<>("mysql:8.0")
      .withExposedPorts(MYSQL_PORT)
      .withEnv("MYSQL_ROOT_PASSWORD", "root")
      .withEnv("MYSQL_DATABASE", "boilerplate_db")
      .withEnv("MYSQL_USER", "boilerplate")
      .withEnv("MYSQL_PASSWORD", "boilerplate")
      // init.sql 의 한글 시드 데이터가 깨지지 않도록 클라이언트 문자셋 협상을 건너뛴다
      .withCommand(
          "--character-set-server=utf8mb4",
          "--collation-server=utf8mb4_unicode_ci",
          "--skip-character-set-client-handshake")
      .withCopyFileToContainer(
          MountableFile.forHostPath("docker/init.sql"),
          "/docker-entrypoint-initdb.d/init.sql")
      // 초기화용 임시 서버(port: 0)가 아니라 실제 서버가 3306 에서 뜰 때까지 기다린다
      .waitingFor(Wait.forLogMessage(".*mysqld: ready for connections.*port: 3306\\s.*", 1));

  private static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.0")
      .withExposedPorts(REDIS_PORT);

  static {
    MYSQL.start();
    REDIS.start();
  }

  @DynamicPropertySource
  static void registerProperties(DynamicPropertyRegistry registry) {
    registry.add("main.datasource.writer-jdbc-url", IntegrationTestSupport::jdbcUrl);
    registry.add("main.datasource.reader-jdbc-url", IntegrationTestSupport::jdbcUrl);
    registry.add("redis.stand-alone.host", REDIS::getHost);
    registry.add("redis.stand-alone.port", () -> REDIS.getMappedPort(REDIS_PORT));
  }

  private static String jdbcUrl() {
    return String.format(JDBC_URL_FORMAT, MYSQL.getHost(), MYSQL.getMappedPort(MYSQL_PORT));
  }
}
