// Copy button for the created link.
(function () {
    var button = document.getElementById("copy");
    var input = document.getElementById("link");
    var status = document.getElementById("copy-status");
    var hint = document.querySelector(".result__hint");
    var hintText = hint ? hint.textContent : "";
    var resetTimer;

    function showCopied() {
        if (hint) { hint.textContent = hintText; }
        button.textContent = "복사했어요";
        status.textContent = "링크를 복사했어요.";
        clearTimeout(resetTimer);
        resetTimer = setTimeout(function () {
            button.textContent = "복사";
        }, 2000);
    }

    // The failure must be visible: the link is already selected, so the sender can copy it by hand.
    function showFailed() {
        var message = "복사되지 않았어요. 링크를 길게 눌러 직접 복사해 주세요.";
        status.textContent = message;
        if (hint) { hint.textContent = message; }
    }

    // Old way of copying. It also works on pages that are not served over https or localhost.
    function legacyCopy() {
        try {
            return document.execCommand("copy");
        } catch (e) {
            return false;
        }
    }

    function copyLegacyOrFail() {
        if (legacyCopy()) { showCopied(); } else { showFailed(); }
    }

    button.addEventListener("click", function () {
        input.focus();
        input.select();
        input.setSelectionRange(0, input.value.length);   // iPhone needs the range

        if (navigator.clipboard && window.isSecureContext) {
            // If the browser refuses the new way, try the old way before giving up.
            navigator.clipboard.writeText(input.value).then(showCopied, copyLegacyOrFail);
            return;
        }
        copyLegacyOrFail();
    });
})();
