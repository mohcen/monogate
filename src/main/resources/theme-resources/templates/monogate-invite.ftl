<#import "template.ftl" as layout>
<#import "monogate-parts.ftl" as parts>
<@layout.registrationLayout displayMessage=!messagesPerField.existsError('invite') displayInfo=true; section>
  <#if section = "header">
    ${msg("monogateInviteTitle")}
  <#elseif section = "form">
    <form id="kc-monogate-invite-form" class="${properties.kcFormClass!}" action="${url.loginAction}" method="post" novalidate>
      <@parts.input name="invite" label=msg("monogateInviteLabel") value=monogateInvite
        hint=monogateOptional?then(msg("monogateInviteOptional"), "")/>
      <@parts.submit label=msg("doContinue")/>
    </form>
  <#elseif section = "info">
    <a href="${url.loginUrl}">${kcSanitize(msg("backToLogin"))?no_esc}</a>
  </#if>
</@layout.registrationLayout>
