package edu.campus.menu.auth.Service;

import edu.campus.menu.auth.DTO.CaptchaResponse;
import edu.campus.menu.auth.Exception.BusinssException;
import edu.campus.menu.auth.common.Errorcode;
import edu.campus.menu.auth.common.authConstants;
import edu.campus.menu.auth.config.SecurityProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CaptchaService
{
    //去掉容易混淆的 0/O、1/I/L 等字符
    private static final char[] CHARS="ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();
    //随机生成安全数
    private static final SecureRandom RANDOM=new SecureRandom();

    private static final int WIDTH=120;
    private static final int HEIGHT=40;
    private static final int CODE_LENGTH = 4;

    private final StringRedisTemplate redisTemplate;

    private final SecurityProperties properties;

    static {
        //服务器无显示器环境（Linux/K8s）也能用 AWT 画图
        System.setProperty("java.awt.headless", "true");
    }

    public CaptchaResponse generate()
    {
        String code=randomCode();
        String captchaKey= UUID.randomUUID().toString().replace("-","");

        redisTemplate.opsForValue().set(
                authConstants.RedisKeys.captcha(captchaKey),
                code.toLowerCase(),
                properties.getCaptchaTtl()
        );
        String image = "data:image/png;base64," + encodePng(draw(code));
        return new CaptchaResponse(captchaKey, image);
    }

    /**
     * 校验验证码
     * 成功失败都删除key
     * */
    public void verify(String CaptchaKey,String CaptchaCode)
    {
        if(!StringUtils.hasText(CaptchaKey) || !StringUtils.hasText(CaptchaCode))
        {
            throw new BusinssException(Errorcode.CAPTCHA_INVALID);
        }
        //getanddelete()获取的同时删除--原子操作
        String expected=redisTemplate.opsForValue().getAndDelete(authConstants.RedisKeys.captcha(CaptchaKey));
        if(expected==null||!expected.equalsIgnoreCase(CaptchaCode.trim()))
        {
            throw  new BusinssException(Errorcode.CAPTCHA_INVALID);
        }
    }

    private String randomCode()
    {
        StringBuilder builder=new StringBuilder();
        for(int i=0;i<CODE_LENGTH;i++)
        {
            builder.append(CHARS[RANDOM.nextInt(CHARS.length)]);
        }
        return builder.toString();
    }




    private String encodePng(BufferedImage image) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException("验证码图片生成失败", e);
        }
    }


    private BufferedImage draw(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            //浅色背景
            g.setColor(new Color(245, 247, 250));
            g.fillRect(0, 0, WIDTH, HEIGHT);

            //干扰线
            for (int i = 0; i < 6; i++) {
                g.setColor(randomColor(160, 210));
                int x1 = RANDOM.nextInt(WIDTH);
                int y1 = RANDOM.nextInt(HEIGHT);
                int x2 = RANDOM.nextInt(WIDTH);
                int y2 = RANDOM.nextInt(HEIGHT);
                g.drawLine(x1, y1, x2, y2);
            }

            //验证码字符，每个字符随机颜色、轻微旋转
            g.setFont(new Font("Arial", Font.BOLD, 26));
            for (int i = 0; i < code.length(); i++) {
                g.setColor(randomColor(20, 110));
                double theta = (RANDOM.nextDouble() - 0.5) * 0.5;
                int x = 14 + i * 26;
                int y = 30;
                g.rotate(theta, x, y);
                g.drawString(String.valueOf(code.charAt(i)), x, y);
                g.rotate(-theta, x, y);
            }

            //噪点
            for (int i = 0; i < 30; i++) {
                g.setColor(randomColor(120, 200));
                g.fillRect(RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT), 1, 1);
            }
        } finally {
            g.dispose();
        }
        return image;
    }
    private Color randomColor(int min, int max) {
        return new Color(
                min + RANDOM.nextInt(max - min),
                min + RANDOM.nextInt(max - min),
                min + RANDOM.nextInt(max - min)
        );
    }
}

