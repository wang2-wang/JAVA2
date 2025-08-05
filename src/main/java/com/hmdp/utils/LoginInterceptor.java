package com.hmdp.utils;

import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import org.springframework.web.servlet.HandlerInterceptor;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
/*
* 拦截器是由 Spring MVC 框架直接管理的，而不是由 Spring IoC 容器管理。
* 如果你用 @Component 标记拦截器类，Spring 会把它当作一个普通的 Bean 初始化，
* 但 Spring MVC 在注册拦截器时不会自动注入它的依赖（@Resource 可能失效）。
* 因为拦截器的注册方式是new出来的，不是自动装配出来的。
* 所以在拦截器定义变量时，用构造器注入
*  */
public class LoginInterceptor implements HandlerInterceptor {

    public boolean preHandle(HttpServletRequest request , HttpServletResponse response,Object handler)throws Exception{
        //获取请求头的session
        HttpSession session = request.getSession();
        //获取session里的用户
        Object user = session.getAttribute("user");
        //判断是否存在
        if(user == null){
            //不存在拦截
            response.setStatus(401);
            return false;
        }
        //存在保存到ThreadLocal
        UserHolder.saveUser((UserDTO) user);
        return true;
    }
    public void afterCompletion(HttpServletRequest request,HttpServletResponse response,Object handler,Exception ex){
        UserHolder.removeUser();
    }

}


/*
    private StringRedisTemplate stringRedisTemplate;

    public LogInterceptor(StringRedisTemplate stringRedisTemplate){
        this.stringRedisTemplate =  stringRedisTemplate;
    }
public boolean preHandle(HttpServletRequest request , HttpServletResponse response,Object handler,Exception ex){
        //获取请求头的token
       String token = request.getHeader(“authorization”);
       if(StrUtil.isBlank(token)){
            response.setStatus(401);
            return false;
       }
        //获取Redis里的用户,因为用户数据存在HashMap中，所以用entries取，而不是用get取value
        Map<Object,Object> userMap = stringRedisTemplate.opsForHash().entries(token);
        //判断是否存在
        if(userMap isEmpty()){
            //不存在拦截
            response.setStatus(401);
            return false;
        }
        //因为存储的用户数据为Hash数据，所以要转为userDTO对象
        UserDTO userDTO = BeanUtil.fillBeanWithMap(userMap, new UserDTO(),false)
        //存在保存到ThreadLocal
        UserHolder.saveUser(UserDTO);
        //刷新token有效期
        stringRedisTemplate.expire(token,30,TimeUtil.MINUTES);
        return true;
    }
    public void afterCompletion(HttpServletRequest request,HttpServletResponse response,Object handler,Exception ex){
        UserHolder.removeUser();
    }
* */
