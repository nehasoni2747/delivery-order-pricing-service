package nl.delivery.order.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Configuration;

class EnvironmentProfileTest {
  @Configuration(proxyBeanMethods = false)
  static class Config {}

  @Test
  void loadsDeploymentProfilesAndExternalConnectionSettings() {
    for (String profile : new String[] {"test", "acceptance"}) {
      try (var context =
          new SpringApplicationBuilder(Config.class)
              .web(WebApplicationType.NONE)
              .profiles(profile)
              .run(
                  "--SPRING_DATASOURCE_URL=jdbc:postgresql://db.example:5432/orders",
                  "--SPRING_DATASOURCE_USERNAME=test-user",
                  "--SPRING_DATASOURCE_PASSWORD=test-password",
                  "--PRICING_BASE_URL=http://pricing.example:8081")) {
        var env = context.getEnvironment();
        assertThat(env.getPropertySources())
            .anyMatch(source -> source.getName().contains("application-" + profile + ".yml"));
        var profileSource =
            env.getPropertySources().stream()
                .filter(source -> source.getName().contains("application-" + profile + ".yml"))
                .findFirst()
                .orElseThrow();
        assertThat(profileSource.getProperty("spring.datasource.url"))
            .isEqualTo("${SPRING_DATASOURCE_URL}");
        assertThat(profileSource.getProperty("spring.datasource.username"))
            .isEqualTo("${SPRING_DATASOURCE_USERNAME}");
        assertThat(profileSource.getProperty("spring.datasource.password"))
            .isEqualTo("${SPRING_DATASOURCE_PASSWORD}");
        assertThat(profileSource.getProperty("pricing.base-url")).isEqualTo("${PRICING_BASE_URL}");
        assertThat(env.getProperty("spring.datasource.url"))
            .isEqualTo("jdbc:postgresql://db.example:5432/orders");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("test-user");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("test-password");
        assertThat(env.getProperty("pricing.base-url")).isEqualTo("http://pricing.example:8081");
        assertThat(env.getProperty("spring.flyway.enabled")).isEqualTo("true");
      }
    }
  }
}
