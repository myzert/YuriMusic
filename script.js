(function () {
  var root = document.documentElement;
  var $ = function (s) { return document.querySelector(s); };
  var ICON = '<svg class="i"><use href="#ok"/></svg>';

  /* Tur tampilan */
  var tour = [
    { img: "home", alt: "Layar beranda", t: "Beranda yang personal", p: "Sapaan sesuai waktu, filter cepat, dan kartu Daily Mix bergaya manga.", l: ["Filter Anime, J-Rock, Chill, Energize, dan Night drive", "Quick picks untuk lagu yang sering kamu putar", "For You dan More from artis favorit"] },
    { img: "player", alt: "Layar pemutar", t: "Pemutar yang bersih", p: "Sampul besar, kontrol lengkap, dan warna latar mengikuti sampul lagu.", l: ["Acak, sebelumnya, putar, berikutnya, dan ulangi", "Tambah ke Liked Songs dan bagikan lagu", "Panel lirik langsung di bawah pemutar"] },
    { img: "lyrics", alt: "Layar lirik", t: "Lirik mengikuti lagu", p: "Baris yang sedang dinyanyikan tersorot jelas. Pilih mode Lines atau Karaoke.", l: ["Mode Lines dan Karaoke", "Tombol terjemahan lirik", "Kontrol pemutaran tetap terlihat"] },
    { img: "queue", alt: "Layar antrean", t: "Antrean yang bisa diatur", p: "Lihat lagu berikutnya, acak yang akan datang, atau bersihkan antrean sekali ketuk.", l: ["Autoplay bisa dinyalakan atau dimatikan", "Shuffle upcoming dan Clear queue", "Hapus lagu dari antrean dengan tombol silang"] },
    { img: "search", alt: "Layar pencarian", t: "Jelajahi berdasarkan genre", p: "Cari lagu atau telusuri kartu genre berwarna: J-Rock, Anime, City Pop, Vocaloid, dan lainnya.", l: ["Kolom cari yang besar dan jelas", "Browse all dengan kartu genre", "Mini player selalu tersedia"] },
    { img: "settings", alt: "Layar pengaturan", t: "Pengaturan lengkap", p: "Atur kualitas audio dan video, tema, warna aksen, dan ikon aplikasi.", l: ["Audio: High, Medium 128k, Data Saver 64k", "Video: 1080p, 720p, 480p, 360p", "Piringan hitam di pemutar dan 10 warna aksen"] }
  ];
  var shot = $("#shot"), tt = $("#tt"), tabs = document.querySelectorAll("#tabs button");
  function show(i) {
    var d = tour[i];
    tabs.forEach(function (b, k) { b.classList.toggle("on", k === i); b.setAttribute("aria-selected", k === i); });
    shot.style.opacity = 0;
    setTimeout(function () { shot.src = "assets/" + d.img + ".webp"; shot.alt = d.alt; shot.style.opacity = 1; }, 150);
    tt.innerHTML = "<h3>" + d.t + "</h3><p>" + d.p + "</p><ul>" + d.l.map(function (x) { return "<li>" + ICON + "<span>" + x + "</span></li>"; }).join("") + "</ul>";
  }
  tabs.forEach(function (b) { b.addEventListener("click", function () { show(+b.dataset.i); }); });
  show(0);

  /* Warna aksen */
  var cols = [["Manga", "#aaff00"], ["Classic", "#1ed760"], ["Acid", "#8be800"], ["Electric", "#0aa6ff"], ["Cyber", "#ff2d95"], ["Crimson", "#ff3b30"], ["Royal", "#9b51e0"], ["Solar", "#ff9500"], ["Mint", "#00f5d4"], ["Pure", "#ffd60a"]];
  var sw = $("#sw");
  cols.forEach(function (c, i) {
    var b = document.createElement("button");
    b.innerHTML = "<i style='background:" + c[1] + "'></i>" + c[0];
    b.setAttribute("aria-label", "Warna " + c[0]);
    if (!i) b.className = "on";
    b.onclick = function () {
      root.style.setProperty("--acc", c[1]);
      document.querySelectorAll("#sw button").forEach(function (x) { x.classList.remove("on"); });
      b.classList.add("on");
      try { localStorage.setItem("ym-acc", i); } catch (e) {}
    };
    sw.appendChild(b);
  });

  /* Tema gelap / terang */
  var modeBtn = $("#mode");
  function setMode(m) {
    if (m === "light") root.setAttribute("data-m", "light"); else root.removeAttribute("data-m");
    var lm = $("#lm"), ls = $("#lightshot");
    lm.checked = m === "light";
    ls.src = "assets/" + (m === "light" ? "light" : "home") + ".webp";
    ls.alt = m === "light" ? "Tema Manga-paper terang" : "Tema Manga gelap";
    modeBtn.innerHTML = '<svg class="i"><use href="#' + (m === "light" ? "moon" : "sun") + '"/></svg>';
    try { localStorage.setItem("ym-mode", m); } catch (e) {}
  }
  modeBtn.onclick = function () { setMode(root.hasAttribute("data-m") ? "dark" : "light"); };
  $("#lm").onchange = function (e) { setMode(e.target.checked ? "light" : "dark"); };
  try {
    var sm = localStorage.getItem("ym-mode"), sa = localStorage.getItem("ym-acc");
    if (sm) setMode(sm);
    if (sa !== null && cols[sa]) document.querySelectorAll("#sw button")[sa].click();
  } catch (e) {}

  /* Piringan hitam */
  $("#spin").onchange = function (e) {
    document.querySelectorAll(".vinyl").forEach(function (v) { v.classList.toggle("paused", !e.target.checked); });
  };

  /* Menu mobile */
  var burger = $("#burger"), menu = $("#menu");
  burger.onclick = function () { menu.classList.toggle("open"); };
  menu.addEventListener("click", function () { menu.classList.remove("open"); });

  /* Salin tautan */
  $("#cp").onclick = function () {
    var url = $("#u").textContent, msg = $("#msg");
    function ok() { msg.textContent = "Tautan disalin."; setTimeout(function () { msg.textContent = ""; }, 2500); }
    if (navigator.clipboard) navigator.clipboard.writeText(url).then(ok, function () { msg.textContent = "Gagal menyalin. Salin manual dari kotak di atas."; });
    else msg.textContent = "Salin manual dari kotak di atas.";
  };

  /* Unduh langsung dari rilis GitHub terbaru */
  var REPO = "myzert/YuriMusic", btn = $("#dlbtn"), txt = $("#dltxt"), info = $("#relinfo"), list = $("#assets"), hero = $("#dlhero");
  function esc(s) { return String(s).replace(/[&<>"']/g, function (c) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]; }); }
  function mb(n) { return (n / 1048576).toFixed(1) + " MB"; }
  function fail(m) {
    txt.textContent = "Unduhan belum tersedia";
    info.innerHTML = m + ' Coba lagi nanti atau lihat <a class="lnk" href="https://github.com/' + REPO + '/releases" target="_blank" rel="noopener">halaman rilis</a>.';
  }
  fetch("https://api.github.com/repos/" + REPO + "/releases/latest", { headers: { Accept: "application/vnd.github+json" } })
    .then(function (r) { if (!r.ok) throw new Error(r.status === 403 || r.status === 429 ? "limit" : r.status === 404 ? "none" : "err"); return r.json(); })
    .then(function (d) {
      var apks = (d.assets || []).filter(function (a) { return /\.apk$/i.test(a.name); });
      if (!apks.length) return fail("Rilis terbaru belum memiliki file APK.");
      var main = apks.filter(function (a) { return /universal|arm64/i.test(a.name); })[0] || apks[0];
      btn.href = main.browser_download_url; btn.removeAttribute("aria-disabled"); btn.setAttribute("download", main.name);
      txt.textContent = "Unduh APK " + (d.tag_name || "") + " (" + mb(main.size) + ")";
      hero.href = main.browser_download_url; hero.setAttribute("download", main.name);
      var dt = d.published_at ? new Date(d.published_at).toLocaleDateString("id-ID", { day: "numeric", month: "long", year: "numeric" }) : "";
      info.textContent = "Versi " + (d.tag_name || d.name || "terbaru") + (dt ? ", dirilis " + dt : "") + ". Total diunduh: " + apks.reduce(function (s, a) { return s + (a.download_count || 0); }, 0) + " kali.";
      if (apks.length > 1) list.innerHTML = apks.map(function (a) {
        return '<a href="' + esc(a.browser_download_url) + '" download><svg class="i"><use href="#dl"/></svg><span>' + esc(a.name) + "</span><small>" + mb(a.size) + "</small></a>";
      }).join("");
    })
    .catch(function (e) { fail(e.message === "limit" ? "Batas permintaan GitHub tercapai, coba lagi beberapa menit lagi." : e.message === "none" ? "Belum ada rilis yang dipublikasikan." : "Data rilis tidak bisa dimuat sekarang."); });
})();
