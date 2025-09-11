package tech.mhuang.pacebox.sms.yunpian;

import com.yunpian.sdk.YunpianClient;
import com.yunpian.sdk.constant.YunpianConstant;
import tech.mhuang.pacebox.core.dict.BasicDict;
import tech.mhuang.pacebox.core.sugar.Attempt;
import tech.mhuang.pacebox.core.util.ObjectUtil;
import tech.mhuang.pacebox.sms.BaseSmsHandler;
import tech.mhuang.pacebox.sms.SmsFieldProperties;
import tech.mhuang.pacebox.sms.domain.SmsSendRequest;
import tech.mhuang.pacebox.sms.domain.SmsSendResult;

import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;

/**
 * 云片短信发送
 *
 * @author mhuang
 * @since 1.0.0
 */
public class YunpianSmsHandler implements BaseSmsHandler {
    private YunpianClient client;

    @Override
    public void setFieldProperties(SmsFieldProperties properties) {
        client = new YunpianClient(properties.getAccessKey());
        client.init();
    }

    @Override
    public SmsSendResult send(SmsSendRequest smsSendRequest) {
        return Attempt.invoke(()->{
             Map<String, String> param = new HashMap<>(10);
                    param.put(YunpianConstant.MOBILE, smsSendRequest.getMobile());
                    param.put(YunpianConstant.TPL_ID, smsSendRequest.getTemplateCode());
                    param.put(YunpianConstant.TPL_VALUE, formatTplValue(smsSendRequest.getTemplateParam()));
                    param.put(YunpianConstant.CALLBACK_URL, smsSendRequest.getCallBackUrl());
                    return client.sms().single_send(param);
        },response ->{
            SmsSendResult.SmsSendResultBuilder builder = SmsSendResult.builder();
            builder.withSuccess(response.isSucc())
                    .withExtendParam(smsSendRequest.getExtendParam())
                    .withMessage(response.getMsg());
            if (response.isSucc()) {
                return builder.withBizId(String.valueOf(response.getData().getSid()))
                        .build();
            }
            return builder.withThrowable(response.getThrowable()).build();
        },error -> {
            SmsSendResult.SmsSendResultBuilder builder = SmsSendResult.builder();
            return builder.withThrowable(error).withExtendParam(smsSendRequest.getExtendParam()).build();
        });
    }

    private static String formatTplValue(BasicDict templateParams) {
        if (ObjectUtil.isEmpty(templateParams)) {
            return "";
        }
        // 参考 https://www.yunpian.com/official/document/sms/zh_cn/introduction_demos_encode_sample 格式化
        StringJoiner joiner = new StringJoiner("&");
        templateParams.forEach((key, value) -> joiner.add(String.format("#%s#=%s", key,
                URLEncoder.encode(String.valueOf(value), Charset.defaultCharset()))));
        return joiner.toString();
    }
}