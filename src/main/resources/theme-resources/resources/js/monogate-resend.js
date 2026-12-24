const button = document.getElementById("monogate-resend");

if (button) {
  const label = button.textContent;
  const end = Date.now() + Number(button.dataset.wait) * 1000;

  const tick = () => {
    const left = Math.ceil((end - Date.now()) / 1000);
    button.disabled = left > 0;
    button.textContent = left > 0 ? `${label} (${left})` : label;
    if (left > 0) {
      setTimeout(tick, 500);
    }
  };

  tick();
}
