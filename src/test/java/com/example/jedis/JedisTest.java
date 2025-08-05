package com.example.jedis;

import com.example.jedis.util.JedisConnectionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.Jedis;

import java.util.HashMap;

public class JedisTest {
    private Jedis jedis;

    @BeforeEach
    void setUp(){
        //建立连接
        //jedis = new Jedis("192.168.223.130",6379);
        jedis = JedisConnectionFactory.getJedis();  // 使用连接池
        //设置密码
        jedis.auth("123456");
        //选择库
        jedis.select(0);
        System.out.println("连接状态: " + jedis.ping());
    }

    @Test
    void testString(){
        //就是Redis里那些命令
        String result = jedis.set("name","虎哥");
        System.out.println("result=" + result);
        String name = jedis.get("name");
        System.out.println("name=" + name);
    }
    @Test
    void testHash(){
        HashMap<String,String> map =new HashMap<>();
        map.put("name","Lucy");map.put("age","21");map.put("sex","woman");
        jedis.hmset("user:1",map);
        jedis.hincrBy("user:1","age",2);
        jedis.hsetnx("user:1","phone","13012346789");
        System.out.println(jedis.hgetAll("user:1"));
        System.out.println(jedis.hkeys("user:1"));
        System.out.println(jedis.hvals("user:1"));

    }

    @AfterEach  //释放资源
    void tearDown(){
        if(jedis != null){
            jedis.close();
        }
    }
}
