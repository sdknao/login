package com.shiguang.takeout.service;

import com.shiguang.takeout.common.BusinessException;
import com.shiguang.takeout.common.JwtUtil;
import com.shiguang.takeout.dto.UserLoginDTO;
import com.shiguang.takeout.entity.User;
import com.shiguang.takeout.mapper.UserMapper;
import com.shiguang.takeout.vo.UserLoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户端登录：手机号 + 短信验证码
 *
 * ★ 改进①（任务1）：验证码改为真随机 + 控制台模拟发送
 *   - 原来是固定验证码 123456（演示用），任何人都能登录任意手机号，这是重大安全漏洞；
 *   - 现在改为每次调用 sendCode 都生成 6 位真随机数字，存进 CODE_CACHE，
 *     并且不再把验证码返回给前端，而是打印在后端控制台（模拟短信发送）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserAuthService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    /** ★改进①：临时缓存验证码的 Map：手机号 -> 验证码 */
    private static final Map<String, String> CODE_CACHE = new ConcurrentHashMap<>();

    /**
     * 发送验证码（★改进①）
     *
     * 1. 校验手机号格式
     * 2. 生成 6 位真随机数字验证码（000000~999999）
     * 3. 存入 CODE_CACHE
     * 4. 打印到控制台代替发短信，要在控制台能看到验证码
     * 5. 返回固定提示“验证码已发送”，不再返回明文验证码
     */
    public String sendCode(String phone) {
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException("手机号格式不正确");
        }

        // 生成 6 位真随机数字验证码，不足 6 位前面补 0
        String code = String.format("%06d", new Random().nextInt(1000000));

        // 存入缓存
        CODE_CACHE.put(phone, code);

        // 模拟短信发送：打印到控制台
        log.info("【模拟短信】手机号 {} 的验证码为：{}", phone, code);
        System.out.println("===== 【模拟短信发送】手机号：" + phone + "，验证码：" + code + " =====");

        // 不再返回明文验证码
        return "验证码已发送";
    }

    /**
     * 登录 / 注册（★改进①：从 CODE_CACHE 取验证码比对，成功后 remove）
     */
    public UserLoginVO login(UserLoginDTO dto) {
        // ① 校验验证码：从缓存取，与页面提交的比对
        String cachedCode = CODE_CACHE.get(dto.getPhone());
        if (cachedCode == null || !cachedCode.equals(dto.getCode())) {
            throw new BusinessException("验证码不正确");
        }
        // 校验通过后立即清除，防止同一个验证码重复使用
        CODE_CACHE.remove(dto.getPhone());

        // ② 按手机号查人
        User user = userMapper.getByPhone(dto.getPhone());
        boolean isNew = false;

        // ③ 查不到 —— 这就是新用户，就地完成注册
        if (user == null) {
            user = new User();
            user.setPhone(dto.getPhone());
            user.setName("食光用户" + dto.getPhone().substring(7));
            userMapper.insert(user);
            isNew = true;
        }

        // ④ 签发用户端令牌
        String token = jwtUtil.createUserToken(user.getId());
        return new UserLoginVO(token, user.getId(), user.getPhone(), user.getName(), isNew);
    }

    public User getById(Long id) {
        return userMapper.getById(id);
    }
}
