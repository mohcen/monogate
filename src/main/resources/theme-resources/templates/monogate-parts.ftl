<#macro input name label value="" type="text" autocomplete="off" hint="">
  <#local error = messagesPerField.getFirstError(name)!"">
  <#local modern = properties.kcFormLabelTextClass??>
  <div class="${properties.kcFormGroupClass!}">
    <div class="${properties.kcFormGroupLabelClass!}">
      <label for="${name}" class="${(modern)?then(properties.kcFormLabelClass!, properties.kcLabelClass!)}">
        <span class="${properties.kcFormLabelTextClass!}">${label}</span>
      </label>
    </div>
    <#if modern>
      <span class="${properties.kcInputClass!} <#if error?has_content>${properties.kcError!}</#if>">
        <@control name=name value=value type=type autocomplete=autocomplete error=error css="" hint=hint/>
      </span>
    <#else>
      <@control name=name value=value type=type autocomplete=autocomplete error=error css=properties.kcInputClass! hint=hint/>
    </#if>
    <#if hint?has_content>
      <div id="${name}-hint" class="${properties.kcFormHelperTextClass!} monogate-hint">${hint}</div>
    </#if>
    <#if error?has_content>
      <div id="input-error-${name}" class="${properties.kcInputErrorMessageClass!} monogate-error" role="alert">${error}</div>
    </#if>
  </div>
</#macro>

<#macro control name value type autocomplete error css hint>
  <input id="${name}" name="${name}" type="${type}" value="${value}" class="${css}" autocomplete="${autocomplete}" autofocus
    <#if autocomplete == "one-time-code">inputmode="numeric" dir="ltr"</#if>
    <#if error?has_content>aria-invalid="true" aria-describedby="input-error-${name}"<#elseif hint?has_content>aria-describedby="${name}-hint"</#if>>
</#macro>

<#macro submit label name="next">
  <div class="${properties.kcFormGroupClass!}">
    <button class="${properties.kcButtonClass!} ${properties.kcButtonPrimaryClass!} ${properties.kcButtonBlockClass!} ${properties.kcButtonLargeClass!}"
            type="submit" name="${name}" value="on">${label}</button>
  </div>
</#macro>
