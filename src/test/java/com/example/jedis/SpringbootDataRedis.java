package com.example.jedis;

import com.example.MyApplicationClass;
import com.example.jedis.pojo.User;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import javax.annotation.Resource;

@SpringBootTest(classes = MyApplicationClass.class)
class SpringbootDaraRedis {
    @Resource  //注入RedisTemplate
    //private RedisTemplate redisTemplate;
    //使用自定义RedisTemplate
    private RedisTemplate<String,Object> redisTemplate;
    @Test
    void testString(){
        //插入一条string类型数据
        //RedisTemplate可以接收任意Object作为值写入Redis，默认采用JDK序列化
        redisTemplate.opsForValue().set("name","lisi");
        //读取
        Object name = redisTemplate.opsForValue().get("name");
        System.out.println("name ="+ name);
    }
    //写入对象类型数据
    @Test
    void testSaveUser(){
        redisTemplate.opsForValue().set("user:2",new User("lala",21));
        //"{"@class":"com.example.jedis.pojo.User","name":"lala","age":21}"
        //为了在反序列化时知道对象类型，JSON序列化器会将类的class类型写入JSON结果，存入Redis，详细看RedisConfig
        User o =(User) redisTemplate.opsForValue().get("user:2");
        System.out.println("o = "+ o);
    }

}
//序列化是指将对象或数据结构转换为一种可以存储或传输的格式的过程。
/*  RedisTemplate 的序列化机制解析
 * RedisTemplate可以接收任意 Object作为值写入 Redis，这是因为RedisTemplate内部处理了序列化过程
 *当你使用 RedisTemplate的 opsForValue().set(key, value) 等方法时，
 * 将Java对象通过ObjectOutputStream序列化为字节数组。将字节数组存储到 Redis中
 * 当获取数据时：从 Redis读取字节数组。将字节数组反序列化为Java对象
 *
 * 改变序列化方式：自定义RedisTemplate, 在RedisConfig，
 * 可以使得在Redis存储的数据，是可读的原本的数据
 *
 * Spring提供了StringRedisTemplate类，key和value都是String序列化器，省去了自定义RedisConfig
 * 详见RedisStringTest
 * */