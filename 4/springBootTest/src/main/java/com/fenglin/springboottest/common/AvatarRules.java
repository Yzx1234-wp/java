package com.fenglin.springboottest.common;

import java.util.Base64;
import java.util.Locale;

/** 头像规则唯一事实源：只允许 JPG / PNG / WebP data URI，解码后不超过 1MB。 */
public final class AvatarRules {

    public static final int MAX_BYTES = 1024 * 1024;
    private static final int MAX_BASE64_CHARS = ((MAX_BYTES + 2) / 3) * 4;

    private AvatarRules() {
    }

    /** 校验图片 data URI，null/空白表示恢复默认头像；不合法时抛出 IllegalArgumentException。 */
    public static String validate(String avatar) {
        if (avatar == null || avatar.isBlank()) {
            return null;
        }
        if (avatar.length() > MAX_BASE64_CHARS + 128) {
            throw new IllegalArgumentException("头像不能超过 1MB，请压缩或更换图片");
        }
        int comma = avatar.indexOf(',');
        if (comma < 0 || !avatar.substring(0, comma).matches("(?i)^data:image/(jpeg|jpg|png|webp);base64$")) {
            throw new IllegalArgumentException("头像仅支持 JPG、PNG 或 WebP 图片");
        }
        String encoded = avatar.substring(comma + 1);
        if (encoded.isEmpty()) {
            throw new IllegalArgumentException("头像图片内容为空");
        }
        final byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("头像图片格式不正确");
        }
        if (bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw new IllegalArgumentException("头像不能超过 1MB，请压缩或更换图片");
        }
        String type = avatar.substring(0, comma).toLowerCase(Locale.ROOT);
        boolean valid = (type.contains("jpeg") && bytes.length >= 3
                && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff)
                || (type.contains("png") && bytes.length >= 8
                && (bytes[0] & 0xff) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G')
                || (type.contains("webp") && bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P');
        if (!valid) {
            throw new IllegalArgumentException("头像文件内容与图片格式不匹配");
        }
        return avatar;
    }
}
