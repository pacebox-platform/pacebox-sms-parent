package tech.mhuang.pacebox.sms.qiniu;

import com.qiniu.common.QiniuException;
import com.qiniu.sms.SmsManager;
import com.qiniu.util.Auth;
import tech.mhuang.pacebox.core.sugar.Attempt;
import tech.mhuang.pacebox.core.util.CollectionUtil;
import tech.mhuang.pacebox.sms.BaseSmsHandler;
import tech.mhuang.pacebox.sms.SmsFieldProperties;
import tech.mhuang.pacebox.sms.domain.SmsSendRequest;
import tech.mhuang.pacebox.sms.domain.SmsSendResult;

import java.util.HashMap;
import java.util.Map;

/**
 * 七牛云短信
 *
 * @author mhuang
 * @since 1.0.0
 */
public class QiniuSmsHandler implements BaseSmsHandler {

    private SmsManager smsManager;
    private SmsFieldProperties properties;
    @Override
    public void setFieldProperties(SmsFieldProperties properties) {
        this.properties = properties;
        Auth auth = Auth.create(properties.getAccessKey(),properties.getAccessSecret());
        smsManager = new SmsManager(auth);
    }

    @Override
    public SmsSendResult send(SmsSendRequest smsSendRequest) {
        Map<String,String> param = new HashMap<>();
        if(CollectionUtil.isNotEmpty(smsSendRequest.getTemplateParam())){
            smsSendRequest.getTemplateParam().forEach((key,value)->{
                param.put(key,(String)value);
            });
        }
        return Attempt.invoke(()-> {
            try {
                return smsManager.sendMessage(smsSendRequest.getTemplateCode(),
                    smsSendRequest.getMobile().split(","),
                    param);
            } catch (QiniuException e) {
                throw new RuntimeException(e);
            }
        }, response->{
            SmsSendResult.SmsSendResultBuilder builder = SmsSendResult.builder();
            try {
                return builder.extendParam(smsSendRequest.getExtendParam()).success(response.isOK()).message(response.bodyString()).requestId(response.reqId).build();
            } catch (QiniuException e) {
                throw new RuntimeException(e);
            }
        },error -> {
            SmsSendResult.SmsSendResultBuilder builder = SmsSendResult.builder();
            return builder.extendParam(smsSendRequest.getExtendParam()).throwable(error).build();
        });
    }
}
