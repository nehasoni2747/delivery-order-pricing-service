package nl.delivery.pricing.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Configuration;

class EnvironmentProfileTest {
  @Configuration(proxyBeanMethods = false)
  static class Config {}

  @Test
  void loadsDeploymentProfilesAlongsideSharedTariffs() {
    for (String profile : new String[] {"test", "acceptance"}) {
      try (var context =
          new SpringApplicationBuilder(Config.class)
              .web(WebApplicationType.NONE)
              .profiles(profile)
              .run("--SERVER_PORT=18081")) {
        var env = context.getEnvironment();
        assertThat(env.getPropertySources())
            .anyMatch(source -> source.getName().contains("application-" + profile + ".yml"));
        assertThat(env.getProperty("server.port")).isEqualTo("18081");
        assertThat(env.getProperty("tariff.max-weight-grams")).isEqualTo("20000");
        assertThat(env.getProperty("tariff.base-prices.STANDARD")).isEqualTo("4.95");
      }
    }
  }
}
