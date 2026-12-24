<#import "template.ftl" as layout>
<@layout.emailLayout>
<p>${msg("monogateCodeIntro", realmName)}</p>
<p dir="ltr" style="font-size:28px;font-weight:600;letter-spacing:6px;margin:16px 0;">${code}</p>
<p>${msg("monogateCodeExpiry", minutes)}</p>
<p>${msg("monogateCodeIgnore")}</p>
</@layout.emailLayout>
