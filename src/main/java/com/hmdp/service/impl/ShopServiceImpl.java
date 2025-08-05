package com.hmdp.service.impl;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.hmdp.dto.Result;
import com.hmdp.entity.Shop;
import com.hmdp.mapper.ShopMapper;
import com.hmdp.service.IShopService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.utils.RedisData;
import jdk.jpackage.internal.Executor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 *  服务实现类
 * </p>
 *在java中不能将基本数据类型强制类型转换成String
 * 例如要想将 Long类型的id变为String
 * 可以用String.valueOf(id) 或 Long.toString()，也可以用字符串+id拼接
 *
 * ”“（空字符串）与null区别
 * ”“是长度为0的字符串，分配到内存中但内容为空。 表示 有值，但值为空
 * null未分配内存，表示不存在
 */
@Service
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements IShopService {
    @Resource
    StringRedisTemplate stringRedisTemplate;

    @Override
    //缓存穿透+缓存击穿
    public Result queryById(Long id) {
        //缓存穿透
        //Shop shop =  queryWithPassThrough(id);
        //互斥锁解决缓存击穿+穿透
        Shop shop =  queryWithMutex(id);
        //逻辑过期
        //Shop shop = queryWithExpire(id);
        if (shop == null) {
            return Result.fail("店铺不存在");
        }
        return Result.ok(shop);
    }

    @Override
    //主动更新
    public Result update(Shop shop) {
        Long id = shop.getId();
        if (id == null) {
            return Result.fail("id不为空");
        }
        //主动更新，更新数据库
        updateById(shop);
        //删除缓存
        stringRedisTemplate.delete(Long.toString(id));
        return Result.ok();
    }

    @Override
    //缓存穿透
    //先提交商铺id，从Redis查询商铺缓存，判断是否命中，命中直接返回，未命中根据id查询数据库，还不存在就是id错误，存在就写入Redis，再返回数据
    public Shop queryWithPassThrough(Long id) {
        //从Redis查询商铺缓存, String类型得到的是JSON数据
        String shopJson = stringRedisTemplate.opsForValue().get(id);
        //判断Redis中是否存在，
        //{防止缓存穿透中缓存空对象方法，还要在此判断是否为null}
        if (StrUtil.isNotBlank(shopJson)){
            //存在返回,因为是JSON格式，所以要转换为对象形式 将shopJson转换为shop对象
            Shop shop = JSONUtil.toBean(shopJson, Shop.class);
            return shop;
        }
        if(shopJson != null){
            return null;
        }
        //Redis不存在，根据id查询数据库
        Shop shop = getById(id);//Mybatis-plus提供
        //数据库还不存在，就报错。 {还要将null缓存到Redis（防止缓存穿透）}
        if (shop == null) {
            //null写入Redis,  value是非空的所以不能写null，要写空字符串
            stringRedisTemplate.opsForValue().set(String.valueOf(id),"",2,TimeUnit.MINUTES);
            return null;
        }
        //存在，写入Redis，返回数据    set的key是字符串类型，且value应为JSON格式   设置超出时间（超时剔除）
        stringRedisTemplate.opsForValue().set(String.valueOf(id),JSONUtil.toJsonStr(shop),30, TimeUnit.MINUTES);
        return shop;
    }

    @Override
    //基于互斥锁解决缓存击穿
    public Shop queryWithMutex(Long id) {
        //从Redis查询商铺缓存
        String shopJson = stringRedisTemplate.opsForValue().get(id);
        //判断Redis中是否存在，
        if (StrUtil.isNotBlank(shopJson)){
            //存在返回数据
            Shop shop = JSONUtil.toBean(shopJson, Shop.class);
            return shop;
        }
        //{防止缓存穿透中缓存空对象方法，还要在此判断是否为null}
        if(shopJson != null){  return null;}
        Shop shop = null;
        //Redis不存在，
        //在此获取互斥锁
        try {
        boolean isLock = tryLock(String.valueOf(id));
        //判断锁是否获取成功
        if (!isLock) {
            //锁获取失败，休眠并重试
            Thread.sleep(50);
            return queryWithMutex(id);
        }
        //锁获取成功根据id查询数据库,此处还可以再次检查Redis是否存在，存在就不再重建缓存
        //在高并发场景下，仍有可能出现A已经持有锁但B仍然有机会获取锁的情况
        shop = getById(id);
        //数据库还不存在，就报错。 {还要将null缓存到Redis（防止缓存穿透）}
        if (shop == null) {
            //null写入Redis,
            stringRedisTemplate.opsForValue().set(String.valueOf(id),"",2,TimeUnit.MINUTES);
            return null;
        }
        //存在，写入Redis，返回数据
            stringRedisTemplate.opsForValue().set(String.valueOf(id),JSONUtil.toJsonStr(shop),30, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }finally {
            //释放互斥锁
            unLock(String.valueOf(id));
        }

        return shop;
    }
    //基于逻辑过期解决缓存击穿
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(10);
    public void saveShop2Redis(Long id,Long expireSecond){
        //查询店铺数据
        Shop shop = getById(id);
        //封装逻辑过期时间
        RedisData redisData  = new RedisData();
        redisData.setData(shop);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(expireSecond));
        //写入Redis
        stringRedisTemplate.opsForValue().set(String.valueOf(id), JSONUtil.toJsonStr(redisData));
    }
    public Shop queryWithExpire(Long id){
        //从Redis查询商铺缓存, String类型得到的是JSON数据
        String shopJson = stringRedisTemplate.opsForValue().get(id);
        //判断Redis中是否存在，
        if (StrUtil.isBlank(shopJson)){
            //不存在返回null
            return null;
        }
        //命中需要把JSON反序列化为对象
        RedisData redisData = JSONUtil.toBean(shopJson, RedisData.class);
        JSONObject data = (JSONObject) redisData.getData();
        Shop shop = JSONUtil.toBean(data, Shop.class);
        LocalDateTime expireTime = redisData.getExpireTime();
        //判断是否过期
        if (expireTime.isAfter(LocalDateTime.now())) {
            //未过期直接返回店铺信息
            return shop;
        }
        //已过期，需要缓存重建
        //获取互斥锁
        boolean isLock = tryLock(String.valueOf(id));
        //判断是否获取锁成功
        if (isLock) {
            //成功开启独立线程，实现缓存重建,  还是推荐做双重检查Redis
            EXECUTOR.submit(()-> {
                try {
                    this.saveShop2Redis(id, 30L);
                }catch (Exception e) {
                    throw new RuntimeException(e);
                }finally {
                    //释放锁
                    unLock(String.valueOf(id));
                }
            });
        }
        //失败返回过期店铺信息
        return shop;
    }



    //所谓简单互斥锁，是使用setnx Lock上锁 ，del Lock解锁 为避免死锁可以给Lock添加EXPIRE物理过期时间
    //因为setnx是当key不存在时，设置它的值为value，如果key已存在，则不做任何操作
    private boolean tryLock(String key){
        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", 10, TimeUnit.SECONDS);
        return BooleanUtil.isTrue(flag);
    }

    private void unLock(String key){ stringRedisTemplate.delete(key);}

}
