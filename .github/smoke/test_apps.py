import os
import re
import secrets
import sys

from browser import MAILS, Admin, Browser, last_mail, start_mail

base = sys.argv[1]
realm = sys.argv[2] if len(sys.argv) > 2 else "apps"
admin = Admin(base, realm, os.environ["KC_ADMIN"], os.environ["KC_ADMIN_PASSWORD"])
password = secrets.token_urlsafe(12) + "aA1!"
run = secrets.token_hex(3)
details = dict(firstName="Ann", lastName="Test", password=password, password_confirm=password)


def address(name, domain="mail.example.org"):
    return f"{name}-{run}@{domain}"


def code_for(mail):
    return re.search(r"^\d{6}$", last_mail(mail)[1], re.M).group()


def wrong(code):
    return f"{(int(code) + 1) % 1000000:06d}"


def shop():
    mail = address("shop")
    b = Browser(base, realm).start("shop").shows("Create your account")
    b.send(email="nonsense").shows("Please enter a valid email address")
    b.send(email="x@blocked.example").shows("this email domain is not allowed")
    b.send(email=mail, website="spam").shows("Something went wrong")
    b.send(email=mail.upper()).shows("We sent a message to " + mail)
    code = code_for(mail)
    b.send(code=wrong(code)).shows("This code is not correct")
    assert admin.user(mail) is None
    b.send(code=f" {code[:3]}-{code[3:]} ").shows('value="' + mail + '"').shows("monogate-lock.js")
    b.send(email=address("other"), termsAccepted="on", **details).shows("must stay the one you confirmed")
    b.send(email=mail, **details).shows("agree to our terms")
    assert admin.user(mail) is None
    b.send(email=mail, termsAccepted="on", **details).done()
    user = admin.user(mail)
    assert user["emailVerified"] and user["enabled"], user
    assert user["groups"] == ["/customers"] and "member" in user["roles"], user
    return mail


def known(mail):
    b = Browser(base, realm).start("shop").send(email=mail).shows("We sent a message to " + mail)
    subject, text, _ = last_mail(mail)
    assert subject == "You already have an account" and "reset-credentials" in text, text
    b.send(code="000000").shows("This code is not correct")


def code_limits():
    mail = address("limits")
    b = Browser(base, realm).start("shop").send(email=mail)
    bad = wrong(code_for(mail))
    for _ in range(3):
        b.send(code=bad).shows("This code is not correct")
    b.send(code=code_for(mail)).shows("Too many wrong codes")
    import time
    time.sleep(1.1)
    b.send(resend="on")
    old = code_for(mail)
    time.sleep(1.1)
    b.send(resend="on")
    fresh = code_for(mail)
    if old != fresh:
        b.send(code=old).shows("This code is not correct")
    time.sleep(1.1)
    sent = len(MAILS)
    b.send(resend="on").shows("No more codes")
    assert len(MAILS) == sent
    b.send(change="on").shows("Create your account")


def kiosk():
    mail = address("guest")
    sent = len(MAILS)
    b = Browser(base, realm).start("kiosk", login_hint=mail).shows('value="' + mail + '"')
    b.send(email=mail).shows("Last name")
    b.send(email=mail, **details).done()
    user = admin.user(mail)
    assert user["groups"] == ["/guests"] and not user["emailVerified"], user
    assert len(MAILS) == sent
    Browser(base, realm).start("partner-portal", "auth").send(username=mail, password=password).shows("no access to this application")
    Browser(base, realm).start("shop", "auth").send(username=mail, password=password).done()


def partner():
    mail = address("partner", "trusted.example")
    for old in admin.call("GET", "/users?search=partner-"):
        admin.call("DELETE", f"/users/{old['id']}")
    b = Browser(base, realm).start("partner-portal", invite="PARTNER-2027")
    b.send(email="x@sub.mailinator.com").shows("this email domain is not allowed")
    b.send(email=mail)
    b.send(code=code_for(mail)).shows("Enter your invite code").shows('value="PARTNER-2027"')
    b.send(invite="").shows("not valid")
    b.send(invite="EXPIRED-2020").shows("not valid")
    b.send(invite="PARTNER-2027").shows("Last name")
    b.send(email=mail, termsAccepted="on", **details).shows("waiting for approval")
    user = admin.user(mail)
    assert not user["enabled"] and user["groups"] == ["/partners"], user
    late = address("late", "trusted.example")
    c = Browser(base, realm).start("partner-portal").send(email=late)
    c.send(code=code_for(late)).send(invite="PARTNER-2027").shows("not valid")
    return mail


def approve(mail):
    user = admin.user(mail)
    admin.call("PUT", f"/users/{user['id']}", {**{k: v for k, v in user.items() if k not in ("groups", "roles")}, "enabled": True})
    Browser(base, realm).start("partner-portal", "auth").send(username=mail, password=password).done()


def two_tabs():
    first, second = address("tab"), address("tab2")
    shop_tab = Browser(base, realm).start("shop").send(email=first).shows("We sent a message to " + first)
    kiosk_tab = shop_tab.tab().start("kiosk").shows("Create your account")
    kiosk_tab.send(email=second).shows("Last name").shows(second)
    shop_tab.send(code=code_for(first)).shows("Last name").shows(first).shows("Terms and Conditions")
    kiosk_tab.send(email=first, **details).shows("must stay the one you confirmed")
    kiosk_tab.send(email=second, **details).done()
    assert admin.user(second)["groups"] == ["/guests"] and admin.user(first) is None


def intranet():
    b = Browser(base, realm).start("intranet").shows("Registration is closed")
    assert b.status == 403


def broken_settings():
    client = admin.call("GET", "/clients?clientId=kiosk")[0]
    client["attributes"]["monogate.scenario"] = "typo"
    admin.call("PUT", f"/clients/{client['id']}", client)
    try:
        b = Browser(base, realm).start("kiosk").shows("Registration is not available right now")
        assert b.status == 500
    finally:
        client["attributes"]["monogate.scenario"] = ""
        admin.call("PUT", f"/clients/{client['id']}", client)
    Browser(base, realm).start("kiosk").shows("Create your account")


def company():
    login = dict(directAccessGrantsEnabled=False, secret=secrets.token_urlsafe(24), redirectUris=[f"{base}/realms/{realm}/broker/corp/endpoint"])
    corp = f"corp-{run}"
    mapper = dict(name="dept", protocol="openid-connect", protocolMapper="oidc-usermodel-attribute-mapper",
                  config={"user.attribute": "dept", "claim.name": "dept", "id.token.claim": "true", "jsonType.label": "String"})
    people = [dict(username=dept, email=address(dept, "corp.example"), emailVerified=True, enabled=True, firstName="Co", lastName="Rp",
                   attributes=dict(dept=[dept]), credentials=[dict(type="password", value=password)]) for dept in ("sales", "banned")]
    admin.create_realm(dict(realm=corp, enabled=True, sslRequired="none", users=people,
                            clients=[dict(clientId="apps", publicClient=False, protocolMappers=[mapper], **login)]))
    try:
        oidc = f"{base}/realms/{corp}/protocol/openid-connect"
        admin.call("POST", "/identity-provider/instances", dict(
            alias="corp", providerId="oidc", enabled=True, trustEmail=True, firstBrokerLoginFlowAlias="company login",
            config=dict(clientId="apps", clientSecret=login["secret"], authorizationUrl=oidc + "/auth", tokenUrl=oidc + "/token",
                        clientAuthMethod="client_secret_post", defaultScope="openid profile email",
                        issuer=f"{base}/realms/{corp}", useJwksUrl="true", validateSignature="true", jwksUrl=oidc + "/certs")))
        try:
            Browser(base, realm).start("shop", "auth", kc_idp_hint="corp").send(username="sales", password=password).done()
            user = admin.user(address("sales", "corp.example"))
            assert user["groups"] == ["/partners"] and "member" in user["roles"], user
            Browser(base, realm).start("shop", "auth", kc_idp_hint="corp").send(username="banned", password=password).shows("You cannot sign up here")
            assert admin.user(address("banned", "corp.example")) is None
        finally:
            admin.call("DELETE", "/identity-provider/instances/corp")
    finally:
        admin.delete_realm(corp)


def languages():
    b = Browser(base, realm).start("shop", ui_locales="fa").shows("ساخت حساب کاربری").shows('dir="rtl"')
    mail = address("fa")
    b.send(email=mail)
    code = code_for(mail).translate(str.maketrans("0123456789", "۰۱۲۳۴۵۶۷۸۹"))
    b.send(code=code).shows(mail)
    Browser(base, realm).start("shop", ui_locales="de").shows("Konto erstellen")


if __name__ == "__main__":
    start_mail()
    first = shop()
    known(first)
    code_limits()
    kiosk()
    waiting = partner()
    approve(waiting)
    two_tabs()
    intranet()
    broken_settings()
    company()
    languages()
    print("ok")
