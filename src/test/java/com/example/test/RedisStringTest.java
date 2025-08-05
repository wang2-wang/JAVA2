package com.example.test;

import com.example.MyApplicationClass;
import com.example.jedis.pojo.User;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.annotation.Resource;

@SpringBootTest(classes = MyApplicationClass.class)
class RedisStringTest {
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Test
    void testString(){
        stringRedisTemplate.opsForValue().set("name","xiWi");
        Object name = stringRedisTemplate.opsForValue().get("name");
        System.out.println("name ="+ name);
    }
    private static final ObjectMapper mapper = new ObjectMapper();
    //StringRedisTemplate写入对象类型数据,存储Java对象时要手动完成序列化和反序列化，
    @Test
    void testSaveUser() throws JsonProcessingException {
        //创建对象
        User user = new User("laHua",21);
        //手动序列化
         String json = mapper.writeValueAsString(user);
         //写入数据
        stringRedisTemplate.opsForValue().set("user:3", json);
        //获取数据
        String jsonUser = stringRedisTemplate.opsForValue().get("user:3");
        //手动反序列化
        User user1 = mapper.readValue(jsonUser, User.class);
        System.out.println("user1 = "+ user1);
    }
    @Test
    void testHash(){
        //stringRedisTemplate的Hash类型不是使用Redis命令
        stringRedisTemplate.opsForHash().put("user:4","name","waWa");
        stringRedisTemplate.opsForHash().put("user:4","age","21");
        stringRedisTemplate.opsForHash().get("user:4","name");
        stringRedisTemplate.opsForHash().entries("user:4"); //获取所有键值对
    }
}
