package com.hmdp.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.hmdp.dto.Result;
import com.hmdp.entity.ShopType;
import com.hmdp.mapper.ShopTypeMapper;
import com.hmdp.service.IShopTypeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class ShopTypeServiceImpl extends ServiceImpl<ShopTypeMapper, ShopType> implements IShopTypeService {
    @Resource
    StringRedisTemplate stringRedisTemplate;
    @Override
    public List<ShopType> queryAll() {
        //自设Key主要目的是为了存储和查询非ID关联的集合数据（如全表数据或特定列表）
        String shopTypeJson = stringRedisTemplate.opsForValue().get("shopTypeKey");
        if (StrUtil.isNotBlank(shopTypeJson)) {
            //因为Controller层需要的是List集合所以用toList
            //value为JSON数组格式，类似[{"id":1,"name":"美食","sort":1}, {"id":2,"name":"购物","sort":2}]
            List<ShopType> shopType = JSONUtil.toList(shopTypeJson,ShopType.class);
            return shopType;
        }
        List<ShopType> shopTypes = query().orderByAsc("sort").list();
        if (shopTypes == null) {
            return null;
        }
        stringRedisTemplate.opsForValue().set("shopTypeKey", JSONUtil.toJsonStr(shopTypes));
        return shopTypes;
    }
}
