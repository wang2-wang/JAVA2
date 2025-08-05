package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.LoginFormDTO;
import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import com.hmdp.mapper.UserMapper;
import com.hmdp.service.IUserService;
import com.hmdp.utils.RegexUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Override
    public Result sendCode(String phone, HttpSession session) {
        //1.校验手机号
        if(RegexUtils.isPhoneInvalid(phone)){
            //2.不符合返回错误信息
            return Result.fail("手机号错误");
        }
        //3.符合生成验证码
        String code = RandomUtil.randomNumbers(6);
        //4将其保存到Session中
        session.setAttribute("code",code);
        //5发送验证码
        log.debug(code);
        return Result.ok();
    }

    @Override
    public Result login(LoginFormDTO loginForm, HttpSession session) {
        //1.校验手机号
        if(RegexUtils.isPhoneInvalid(loginForm.getPhone())){
            return Result.fail("手机格式错误");
        }
        //2.校验验证码
        Object code = session.getAttribute("code");
        if(code == null || code == loginForm.getCode()){
            //3不一致报错
            return Result.fail("验证码错误");
        }
        String phone = loginForm.getPhone();
        //4一致根据手机号查用户
        User user = query().eq("phone",phone).one();
        //5判断用户是否存在
        if(user == null){
            //6不存在，创建
            user = createUserWithPhone(phone);
        }
        //7将查询到的用户对象保存到Session,Session有效期30分钟,且登录之后访问一次更新一次
        session.setAttribute("user", BeanUtil.copyProperties(user, UserDTO.class));
        return Result.ok();
    }

    private User createUserWithPhone(String phone) {
        //创建用户
        User user = new User();
        user.setPhone(phone);
        user.setNickName("user_" + RandomUtil.randomString(10));
        //保存用户
        save(user);
        return user;
    }
}
/*设置 Session 属性:session.setAttribute("key", "value");
*获取属性session.getAttribute("key");
* 获取现有 Session，如果没有则创建新的HttpSession session = request.getSession();
*移除 Session 属性  session.removeAttribute("key");
* */


/*
* @Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public Result sendCode(String phone, HttpSession session) {
        //1.校验手机号
        if(RegexUtils.isPhoneInvalid(phone)){
            //2.不符合返回错误信息
            return Result.fail("手机号错误");
        }
        //3.符合生成验证码
        String code = RandomUtil.randomNumbers(6);
        //4将其保存到Redis中,code有效期
        stringRedisTemplate.opsForValue().set(phone,code,2,TimeUtil.MINUTES);
        //5发送验证码
        log.debug(code);
        return Result.ok();
    }

    @Override
    public Result login(LoginFormDTO loginForm, HttpSession session) {
        //1.校验手机号
        if(RegexUtils.isPhoneInvalid(loginForm.getPhone())){
            return Result.fail("手机格式错误");
        }
        //2.校验验证码
        String code = stringRedisTemplate.opsForValue().get(loginForm.getPhone()));
        if(code == null || code == loginForm.getCode()){
            //3不一致报错
            return Result.fail("验证码错误");
        }
        String phone = loginForm.getPhone();
        //4一致根据手机号查用户
        User user = query().eq("phone",phone).one();
        //5判断用户是否存在
        if(user == null){
            //6不存在，创建
            user = createUserWithPhone(phone);
        }
        //7将查询到的用户对象保存到Redis
       //7.1生成token，7.2将user对象转为HashMap存储 7.3存储 7.4有效期 7.5返回客户端
       String token = UUID.randomUUID().toString(true);
       UserDTO userDTO = BeanUtil.copyProperties(user, UserDTO.class)
       Map<String,Object>  map = BeanUtil.beanToMap(userDTO);  //因为userDTO有多个字段，用putALl可以减少代码
       stringRedisTemplate.opsForHash().putAll(token,map);
       stringRedisTemplate.expire(token,30,TimeUtil.MINUTES);
       return Result.ok(token);
    }

    private User createUserWithPhone(String phone) {
        //创建用户
        User user = new User();
        user.setPhone(phone);
        user.setNickName("user_" + RandomUtil.randomString(10));
        //保存用户
        save(user);
        return user;
    }
}
* */