package com.lukxo.campusdate.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.lukxo.campusdate.config.mapper.ServiceProbeMapper;
import org.apache.ibatis.session.SqlSessionFactory;

import javax.sql.DataSource;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@SpringBootTest
@ActiveProfiles("local")
class LocalServicesIntegrationTest {

    private static final String TEST_KEY_PREFIX = "campus-date:integration:";
    private static final Duration TEST_KEY_TTL = Duration.ofSeconds(30);
    private static final String TEST_VALUE = "连接验证";

    @Autowired
    private DataSource dataSource;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ServiceProbeMapper serviceProbeMapper;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Test
    void mybatisPlusExecutesMapperQueryAgainstLocalMysql() {
        assertThat(serviceProbeMapper.selectCurrentDatabase()).isEqualTo("campus_date");
    }

    @Test
    void mybatisPlusUsesProjectConventions() {
        var configuration = sqlSessionFactory.getConfiguration();
        var globalConfig = GlobalConfigUtils.getGlobalConfig(configuration);

        assertThat(configuration.isMapUnderscoreToCamelCase()).isTrue();
        assertThat(globalConfig.getDbConfig().getIdType()).isEqualTo(IdType.ASSIGN_ID);
        assertThat(globalConfig.isBanner()).isFalse();
    }

    @Test
    void mysqlConnectsToProjectDatabase() {
        assertThatCode(() -> {
            try (var connection = dataSource.getConnection();
                 var statement = connection.createStatement();
                 var result = statement.executeQuery("SELECT DATABASE(), 1")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString(1)).isEqualTo("campus_date");
                assertThat(result.getInt(2)).isEqualTo(1);
            }
        }).doesNotThrowAnyException();
    }

    @Test
    void redisSupportsTemporaryKeyRoundTrip() {
        String key = TEST_KEY_PREFIX + UUID.randomUUID();
        try {
            redisTemplate.opsForValue().set(key, TEST_VALUE, TEST_KEY_TTL);
            assertThat(redisTemplate.opsForValue().get(key)).isEqualTo(TEST_VALUE);
        } finally {
            redisTemplate.delete(key);
        }
    }
}
