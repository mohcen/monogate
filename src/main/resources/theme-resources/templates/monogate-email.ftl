<#import "template.ftl" as layout>
<#import "monogate-parts.ftl" as parts>
<@layout.registrationLayout displayMessage=!messagesPerField.existsError('email') displayInfo=true; section>
  <#if section = "header">
    ${msg("monogateEmailTitle")}
  <#elseif section = "form">
    <form id="kc-monogate-email-form" class="${properties.kcFormClass!}" action="${url.loginAction}" method="post" novalidate>
      <@parts.input name="email" label=msg("email") value=monogateEmail type="email" autocomplete="email"/>
      <div hidden>
        <input name="website" type="text" value="" tabindex="-1" autocomplete="off" aria-hidden="true">
      </div>
      <@parts.submit label=msg("doContinue")/>
    </form>
  <#elseif section = "info">
    <a href="${url.loginUrl}">${kcSanitize(msg("backToLogin"))?no_esc}</a>
  </#if>
</@layout.registrationLayout>
