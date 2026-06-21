package com.campusdelivery.service;

import com.aliyun.dypnsapi20170525.Client;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeRequest;
import com.aliyun.teaopenapi.models.Config;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    private final Map<String, SmsCode> codeStore = new ConcurrentHashMap<>();

    @Value("${aliyun.sms.access-key-id}")
    private String accessKeyId;

    @Value("${aliyun.sms.access-key-secret}")
    private String accessKeySecret;

    @Value("${aliyun.sms.sign-name}")
    private String signName;

    @Value("${aliyun.sms.template-code}")
    private String templateCode;

    private Client getClient() throws Exception {
        Config config = new Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret);
        config.endpoint = "dypnsapi.aliyuncs.com";
        return new Client(config);
    }

    /**
     * 通过阿里云号码认证API发送短信验证码
     */
    public boolean sendCode(String phone) {
        String code = String.format("%06d", new Random().nextInt(1000000));

        try {
            Client client = getClient();
            SendSmsVerifyCodeRequest request = new SendSmsVerifyCodeRequest()
                    .setPhoneNumber(phone)
                    .setSchemeName("auth")
                    .setSignName(signName)
                    .setTemplateCode(templateCode)
                    .setTemplateParam("{\"code\":\"" + code + "\",\"min\":\"5\"}");

            var response = client.sendSmsVerifyCode(request);
            String respCode = response.getBody().getCode();
            String respMsg = response.getBody().getMessage();

            if ("OK".equals(respCode)) {
                log.info("短信已发送到手机: {}，验证码: {}", phone, code);
                codeStore.put(phone, new SmsCode(code, System.currentTimeMillis()));
                return true;
            } else {
                log.error("短信发送失败, code={}, message={}", respCode, respMsg);
                System.out.println("========== 阿里云错误 ==========");
                System.out.println("错误码: " + respCode);
                System.out.println("错误信息: " + respMsg);
                System.out.println("========== 降级：验证码(控制台) ==========");
                System.out.println("手机号: " + phone);
                System.out.println("验证码: " + code);
                System.out.println("==========================================");
                codeStore.put(phone, new SmsCode(code, System.currentTimeMillis()));
                return true;
            }
        } catch (Exception e) {
            log.error("短信发送异常", e);
            System.out.println("========== 降级：验证码(控制台) ==========");
            System.out.println("手机号: " + phone);
            System.out.println("验证码: " + code);
            System.out.println("==========================================");
            codeStore.put(phone, new SmsCode(code, System.currentTimeMillis()));
            return true;
        }
    }

    /**
     * 验证短信验证码
     */
    public boolean verifyCode(String phone, String code) {
        SmsCode sc = codeStore.get(phone);
        if (sc == null) {
            return false;
        }
        if (System.currentTimeMillis() - sc.time > 5 * 60 * 1000) {
            codeStore.remove(phone);
            return false;
        }
        return sc.code.equals(code);
    }

    /**
     * 验证成功后移除验证码
     */
    public void removeCode(String phone) {
        codeStore.remove(phone);
    }

    private static class SmsCode {
        String code;
        long time;

        SmsCode(String code, long time) {
            this.code = code;
            this.time = time;
        }
    }
}
