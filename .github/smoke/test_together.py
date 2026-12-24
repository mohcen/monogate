import html
import json
import pathlib
import time

import test_apps
from browser import MAILS, Browser, last_mail, start_mail
from test_apps import admin, base, realm


def eventually(check, seconds=20):
    end = time.time() + seconds
    while time.time() < end:
        if check():
            return
        time.sleep(0.3)
    raise AssertionError("timed out: " + check.__name__)


def workflows():
    names = [w["name"] for w in admin.call("GET", "/workflows") or []]
    for workflow in json.loads(pathlib.Path(__file__).parents[2].joinpath("examples/workflows.json").read_text()):
        if workflow["name"] not in names:
            admin.call("POST", "/workflows", workflow)


def attributes(mail):
    return (admin.user(mail) or {}).get("attributes", {})


def branding():
    for client, colour in (("shop", "#0f766e"), ("kiosk", "#b45309"), ("partner-portal", "#1d4ed8")):
        css = Browser(base, realm).open(f"{base}/realms/{realm}/monotheme/brand.css?client={client}").page
        assert f"--mono-primary: {colour}" in css, css
    page = Browser(base, realm).start("partner-portal").shows("Create your account").page
    assert "https://partner.example/imprint" in page and "js/brand.js" in page
    assert "partner.example" not in Browser(base, realm).start("shop").page


def partner():
    mail = test_apps.partner()

    def admin_told():
        return any(m["to"] == "admin@example.org" and mail in html.unescape(m.get_body(("plain",)).get_content()) for m in MAILS)

    eventually(admin_told)
    assert attributes(mail)["monogate_status"] == ["pending"]
    test_apps.approve(mail)

    def approved():
        return attributes(mail).get("monogate_status") == ["approved"]

    eventually(approved)
    assert last_mail(mail)[0] == "Your account is ready"
    assert attributes(mail)["monogate_scenario"] == ["partner"]


def guest():
    test_apps.kiosk()
    mail = test_apps.address("guest")

    def tagged():
        return attributes(mail).get("guest_of") == ["kiosk"]

    eventually(tagged)


if __name__ == "__main__":
    start_mail()
    settings = admin.call("GET", "")
    settings.update(loginTheme="monotheme", emailTheme="monotheme")
    admin.call("PUT", "", settings)
    profile = admin.call("GET", "/users/profile")
    profile["unmanagedAttributePolicy"] = "ADMIN_VIEW"
    admin.call("PUT", "/users/profile", profile)
    workflows()
    branding()
    mail = test_apps.shop()
    assert "border-radius" in last_mail(mail)[2]
    guest()
    partner()
    print("ok")
