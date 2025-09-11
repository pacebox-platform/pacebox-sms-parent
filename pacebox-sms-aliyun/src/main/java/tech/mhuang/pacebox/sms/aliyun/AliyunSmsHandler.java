package tech.mhuang.pacebox.sms.aliyun;

import com.aliyuncs.CommonRequest;
import com.aliyuncs.CommonResponse;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.http.HttpClientConfig;
import com.aliyuncs.http.MethodType;
import com.aliyuncs.profile.DefaultProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tech.mhuang.pacebox.core.dict.BasicDict;
import tech.mhuang.pacebox.core.exception.ExceptionUtil;
import tech.mhuang.pacebox.core.util.StringUtil;
import tech.mhuang.pacebox.json.BaseJsonService;
import tech.mhuang.pacebox.json.jackson.JacksonJsonService;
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
public class AliyunSmsHandler implements BaseSmsHandler {

    private static final Logger log = LoggerFactory.getLogger(AliyunSmsHandler.class);
    private IAcsClient acsClient;

    private final BaseJsonService jsonConverter = new JacksonJsonService();
    @Override
    public void setFieldProperties(SmsFieldProperties properties) {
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
        SmsSendResult smsResult = SmsSendResult.builder().withExtendParam(smsSendRequest.getExtendParam()).build();
        CommonRequest request = getCommonRequest(AliyunSmsConsts.Action.SEND);
        try {
            request.putQueryParameter("PhoneNumbers", smsSendRequest.getMobile());
            request.putQueryParameter("SignName", smsSendRequest.getSign());
            request.putQueryParameter("TemplateCode", smsSendRequest.getTemplateCode());
            request.putQueryParameter("TemplateParam", jsonConverter.toString(smsSendRequest.getTemplateParam()));
            CommonResponse commonResponse = acsClient.getCommonResponse(request);
            BasicDict rstJson = jsonConverter.toDict(commonResponse.getData());
            String message = rstJson.get("Message",String.class);
            if (StringUtil.equals(rstJson.get("Code",String.class), "OK")) {
                smsResult.setSuccess(true);
                smsResult.setBizId(rstJson.get("BizId",String.class));
                smsResult.setRequestId(rstJson.get("RequestId",String.class));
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