<#import "template.ftl" as layout>
<#import "monogate-parts.ftl" as parts>
<@layout.registrationLayout displayMessage=!messagesPerField.existsError('code'); section>
  <#if section = "header">
    ${msg("monogateCodeTitle")}
  <#elseif section = "form">
    <form id="kc-monogate-code-form" class="${properties.kcFormClass!}" action="${url.loginAction}" method="post" novalidate>
      <@parts.input name="code" label=msg("monogateCodeLabel") autocomplete="one-time-code" hint=monogateSent?then(msg("monogateCodeSentTo", monogateEmail), "")/>
      <@parts.submit label=msg("doContinue")/>
      <div class="monogate-actions">
        <#if monogateCanResend>
          <button type="submit" name="resend" value="on" id="monogate-resend" data-wait="${monogateWait?c}"
                  class="${properties.kcButtonLinkClass!properties.kcButtonClass!}">${msg("monogateCodeResend")}</button>
        </#if>
        <button type="submit" name="change" value="on"
                class="${properties.kcButtonLinkClass!properties.kcButtonClass!}">${msg("monogateCodeChange")}</button>
      </div>
    </form>
    <script type="module" src="${url.resourcesPath}/js/monogate-resend.js"></script>
  </#if>
</@layout.registrationLayout>
