<#import "template.ftl" as layout>
<@layout.emailLayout>
<p>${msg("monogateKnownIntro", realmName)}</p>
<p><a href="${link}">${msg("monogateKnownLink")}</a></p>
<p>${msg("monogateCodeIgnore")}</p>
</@layout.emailLayout>
