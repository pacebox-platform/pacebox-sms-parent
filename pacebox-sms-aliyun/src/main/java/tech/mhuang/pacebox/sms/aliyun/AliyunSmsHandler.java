package tech.mhuang.pacebox.sms.aliyun;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.aliyuncs.CommonRequest;
import com.aliyuncs.CommonResponse;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.http.HttpClientConfig;
import com.aliyuncs.http.MethodType;
import com.aliyuncs.profile.DefaultProfile;
import lombok.extern.slf4j.Slf4j;
import tech.mhuang.pacebox.core.exception.ExceptionUtil;
import tech.mhuang.pacebox.core.util.StringUtil;
import tech.mhuang.pacebox.sms.BaseSmsHandler;
import tech.mhuang.pacebox.sms.SmsFieldProperties;
import tech.mhuang.pacebox.sms.domain.SmsSendRequest;
import tech.mhuang.pacebox.sms.domain.SmsSendResult;

/**
 * 阿里云短信
 *
 * @author mhuang
 * @since 1.0.0
 */
@Slf4j
public class AliyunSmsHandler implements BaseSmsHandler {

    private IAcsClient acsClient;
    private SmsFieldProperties properties;


    @Override
    public void setFieldProperties(SmsFieldProperties properties) {
        this.properties = properties;
        DefaultProfile profile = DefaultProfile.getProfile(properties.getRegion(), properties.getAccessKey(), properties.getAccessSecret());
        if (properties.isUseProxy()) {
            HttpClientConfig httpClientConfig = profile.getHttpClientConfig();
            httpClientConfig.setHttpProxy("http://" + properties.getProxyHost() + ":" + properties.getProxyPort());
            httpClientConfig.setHttpsProxy("https://" + properties.getProxyHost() + ":" + properties.getProxyPort());
        }
        this.acsClient = new DefaultAcsClient(profile);
    }

    @Override
    public SmsSendResult send(SmsSendRequest smsSendRequest) {
        SmsSendResult smsResult = SmsSendResult.builder().extendParam(smsSendRequest.getExtendParam()).build();
        CommonRequest request = getCommonRequest(AliyunSmsConsts.Action.SEND);
        try {
            request.putQueryParameter("PhoneNumbers", smsSendRequest.getMobile());
            request.putQueryParameter("SignName", smsSendRequest.getSign());
            request.putQueryParameter("TemplateCode", smsSendRequest.getTemplateCode());
            request.putQueryParameter("TemplateParam", JSON.toJSONString(smsSendRequest.getTemplateParam()));
            CommonResponse commonResponse = acsClient.getCommonResponse(request);
            JSONObject rstJson = JSON.parseObject(commonResponse.getData());
            String message = rstJson.getString("Message");
            if (StringUtil.equals(rstJson.getString("Code"), "OK")) {
                smsResult.setSuccess(true);
                smsResult.setBizId(rstJson.getString("BizId"));
                smsResult.setRequestId(rstJson.getString("RequestId"));
            } else {
                smsResult.setMessage(message);
            }
        } catch (ClientException e) {
            smsResult.setMessage(ExceptionUtil.getMessage(e));
            smsResult.setThrowable(e);
        }
        return smsResult;
    }

    /**
     * /**
     * 获取通用请求
     *
     * @return 通用请求
     */
    private CommonRequest getCommonRequest(AliyunSmsConsts.Action action) {
        CommonRequest request = new CommonRequest();
        request.setSysMethod(MethodType.POST);
        request.setSysDomain(AliyunSmsConsts.DOMAIN);
        request.setSysVersion(AliyunSmsConsts.VERSION);
        request.setSysAction(action.value);
        return request;
    }
}