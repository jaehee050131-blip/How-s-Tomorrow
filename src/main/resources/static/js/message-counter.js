// Live "0 / 40" counter under the message box (#34).
(function () {
  var input = document.getElementById("message");
  var count = document.getElementById("message-count");
  if (!input || !count) { return; }

 var max = parseInt(input.getAttribute("maxlength"), 10) || 40;

 function update() {
   // Array.from counts a character once, like the server does, even for emoji.
  var length = Array.from(input.value).length;
   count.textContent = length + " / " + max;
   count.classList.toggle("form__count--full", length >= max);
 }

 input.addEventListener("input", update);
  update();
})();
