package com.escala.authservice.config;

import io.lettuce.core.ClientOptions;
import org.springframework.boot.data.redis.autoconfigure.DataRedisProperties;
import org.springframework.boot.data.redis.autoconfigure.LettuceClientOptionsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
class RedisTransportConfiguration {

    @Bean
    LettuceClientOptionsBuilderCustomizer redisTransport(DataRedisProperties redis, Environment environment) {
        String[] profiles = environment.getActiveProfiles();
        boolean local = profiles.length == 1
                && ("development".equals(profiles[0]) || "test".equals(profiles[0]));
        boolean tls = redis.getSsl().isEnabled();
        String user = redis.getUsername();
        if (StringUtils.hasText(redis.getUrl()) || redis.getCluster() != null
                || redis.getSentinel() != null || redis.getMasterreplica() != null
                || (!tls && (!local || StringUtils.hasText(user)))
                || (tls && (!redis.getSsl().isVerifyHostname() || !StringUtils.hasText(user)
                || "default".equals(user) || !StringUtils.hasText(redis.getPassword())))) {
            throw new IllegalStateException("Redis requires a single endpoint with verified TLS and named ACL credentials");
        }

        // Reconnect for future requests, but never replay an uncertain write.
        return options -> options.disconnectedBehavior(ClientOptions.DisconnectedBehavior.REJECT_COMMANDS)
                .replayFilter(command -> true);
    }
}
