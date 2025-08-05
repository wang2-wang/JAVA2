package com.example.jedis.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.transaction.reactive.GenericReactiveTransaction;

@Configuration
public class RedisConfig {
    @Bean
    public RedisTemplate<String,Object> redisTemplate(RedisConnectionFactory connectionFactory){
        //创建RedisTemplate对象
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        //设置连接工厂
        template.setConnectionFactory(connectionFactory);
        //创建JSON序列化工具
        //"{"@class":"com.example.jedis.pojo.User","name":"lala","age":21}"
        //为了在反序列化时知道对象类型，JSON序列化器会将类的class类型写入JSON结果，存入Redis。但会造成内存过大
        //所以不会使用JSON序列化器处理value，而是统一使用String序列化器
        //只能存储string类型的key和value，存储Java对象时要手动完成序列化和反序列化，
        //所以有另一种方式省去了自定义RedisConfig，详见RedisStringTest
        GenericJackson2JsonRedisSerializer jsonRedisSerializer = new GenericJackson2JsonRedisSerializer();
        //设置key的序列化，使用 String序列化器
        template.setKeySerializer(RedisSerializer.string());
        template.setHashKeySerializer(RedisSerializer.string());
        //设置value的序列化，使用JSON序列化器来处理value
        template.setValueSerializer(jsonRedisSerializer);
        template.setHashValueSerializer(jsonRedisSerializer);
        //返回
        return template;
    }
}
