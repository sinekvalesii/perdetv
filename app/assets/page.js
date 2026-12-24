(function () {
  if (window.__perde) return;
  function docs() {
    var l = [document], f = document.querySelectorAll('iframe'), i;
    for (i = 0; i < f.length; i++) { try { if (f[i].contentDocument) l.push(f[i].contentDocument); } catch (e) {} }
    return l;
  }
  function videos() {
    var r = [], d = docs(), i, j, v;
    for (i = 0; i < d.length; i++) { v = d[i].querySelectorAll('video,audio'); for (j = 0; j < v.length; j++) r.push(v[j]); }
    return r;
  }
  function main() {
    var v = videos(), b = null, a = -1, i, s;
    for (i = 0; i < v.length; i++) { s = (v[i].offsetWidth * v[i].offsetHeight) + (v[i].paused ? 0 : 1e7); if (s > a) { a = s; b = v[i]; } }
    return b;
  }
  var box = null;
  window.__perde = {
    css: function (id, text) {
      var s = document.getElementById(id);
      if (!s) { s = document.createElement('style'); s.id = id; (document.head || document.documentElement).appendChild(s); }
      if (s.textContent !== text) s.textContent = text;
    },
    media: function (c) {
      var v = main(); if (!v) return false;
      if (c === 'toggle') { if (v.paused) v.play(); else v.pause(); }
      else if (c === 'play') v.play();
      else if (c === 'pause') v.pause();
      else v.currentTime = Math.max(0, v.currentTime + (+c));
      return true;
    },
    full: function () {
      var l = document.querySelectorAll('video,iframe'), b = null, a = 20000, i, r, p;
      for (i = 0; i < l.length; i++) { r = l[i].offsetWidth * l[i].offsetHeight; if (r > a) { a = r; b = l[i]; } }
      if (!b) return false;
      for (p = b.parentElement; p && p !== document.body; p = p.parentElement) { p.style.setProperty('transform', 'none', 'important'); p.style.setProperty('filter', 'none', 'important'); p.style.setProperty('contain', 'none', 'important'); p.style.setProperty('z-index', '2147483646', 'important'); p.style.setProperty('overflow', 'visible', 'important'); }
      b.style.cssText += ';position:fixed!important;left:0!important;top:0!important;width:100vw!important;height:100vh!important;max-width:none!important;max-height:none!important;margin:0!important;z-index:2147483647!important;background:#000!important';
      if (b.tagName === 'VIDEO') { b.controls = true; try { b.muted = false; var q = b.play(); if (q && q.catch) q.catch(function () { b.muted = true; b.play(); }); } catch (e) {} }
      return true;
    },
    stop: function () { var v = videos(), i; for (i = 0; i < v.length; i++) { try { v[i].pause(); } catch (e) {} } },
    input: function (xr, yr) {
      var e = document.activeElement; box = null;
      if (!e) return null;
      var t = (e.tagName || '').toLowerCase(), ty = (e.type || 'text').toLowerCase();
      var ok = t === 'textarea' || e.isContentEditable ||
        (t === 'input' && /^(text|search|url|email|tel|number|password)$/.test(ty));
      if (!ok || e.readOnly || e.disabled) return null;
      var vv = window.visualViewport, w = vv ? vv.width : window.innerWidth, h = vv ? vv.height : window.innerHeight;
      var r = e.getBoundingClientRect(), x = xr * w, y = yr * h;
      if (x < r.left - 60 || x > r.right + 60 || y < r.top - 40 || y > r.bottom + 40) return null;
      box = e;
      return JSON.stringify({ v: ty === 'password' ? '' : e.isContentEditable ? e.textContent : e.value, s: ty === 'password', h: e.placeholder || e.getAttribute('aria-label') || '' });
    },
    set: function (text) {
      var e = box; if (!e) return false;
      e.focus();
      if (e.isContentEditable) e.textContent = text;
      else {
        var p = e.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
        Object.getOwnPropertyDescriptor(p, 'value').set.call(e, text);
      }
      function fire(n) { var v = document.createEvent('Event'); v.initEvent(n, true, true); return e.dispatchEvent(v); }
      fire('input'); fire('change');
      if (e.tagName === 'TEXTAREA' && !/search/i.test((e.form && e.form.getAttribute('role')) || '') && e.name !== 'q') return true;
      if (e.isContentEditable || e.type === 'password' && !e.form) return true;
      var go = true, n = ['keydown', 'keypress', 'keyup'], i;
      for (i = 0; i < 3; i++) {
        var k = document.createEvent('Event'); k.initEvent(n[i], true, true);
        k.keyCode = k.which = k.charCode = 13; k.key = 'Enter'; k.code = 'Enter';
        if (!e.dispatchEvent(k)) go = false;
      }
      var f = e.form;
      if (go && f) {
        // birden cok bos kutu varsa (giris formu) gonderme, kullanici digerini doldursun
        var q = f.querySelectorAll('input'), empty = 0;
        for (i = 0; i < q.length; i++) if (/^(text|email|tel|password|number)$/.test(q[i].type) && q[i].offsetWidth && !q[i].value) empty++;
        if (!empty) { var b = f.querySelector('button[type=submit],input[type=submit]'); if (b) b.click(); else if (f.requestSubmit) f.requestSubmit(); else f.submit(); }
      }
      return true;
    }
  };
})();
