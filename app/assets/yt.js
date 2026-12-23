(function () {
  var CAP = __CAP__, ADS = __ADS__;
  function size(f) { return Math.min(f.width || 9999, f.height || 9999); }
  // Yalniz donanimin akici cozdugu bicimleri birak: H.264, en fazla CAP satir, 30 kare
  function light(r) {
    var s = r && r.streamingData, l = s && s.adaptiveFormats, i, f, a = [], h = [], rest = [];
    if (!l || !l.length) return;
    for (i = 0; i < l.length; i++) {
      f = l[i];
      if (!/^video/.test(f.mimeType || '')) { rest.push(f); continue; }
      if (!/avc1/.test(f.mimeType)) continue;
      a.push(f); if (size(f) <= CAP && (f.fps || 30) <= 30) h.push(f);
    }
    if (!h.length) for (i = 0; i < a.length; i++) if (size(a[i]) <= CAP) h.push(a[i]);
    if (h.length) s.adaptiveFormats = h.concat(rest);
  }
  var AD = ['adPlacements', 'adSlots', 'playerAds', 'adBreakHeartbeatParams'];
  function walk(o, d) {
    if (!o || typeof o !== 'object' || d > 40) return;
    var i, k;
    if (Array.isArray(o)) {
      for (i = o.length - 1; i >= 0; i--) {
        if (o[i] && typeof o[i] === 'object' && (o[i].adSlotRenderer || o[i].tvMastheadRenderer)) o.splice(i, 1);
        else walk(o[i], d + 1);
      }
    } else for (k in o) walk(o[k], d + 1);
  }
  function clean(o, text) {
    try {
      if (!o || typeof o !== 'object') return o;
      var t = [o, o.playerResponse].concat(Array.isArray(o) ? o : []), i, j;
      for (i = 0; i < t.length; i++) {
        var r = t[i] && t[i].playerResponse ? t[i].playerResponse : t[i];
        if (r && typeof r === 'object') light(r);
        if (ADS && r && typeof r === 'object') for (j = 0; j < AD.length; j++) if (AD[j] in r) delete r[AD[j]];
      }
      if (ADS) if (text === undefined || text.indexOf('adSlotRenderer') >= 0 || text.indexOf('tvMastheadRenderer') >= 0) walk(o, 0);
    } catch (e) {}
    return o;
  }
  var parse = JSON.parse;
  JSON.parse = function (s) { return clean(parse.apply(this, arguments), typeof s === 'string' ? s : ''); };
  if (window.Response && Response.prototype.json) {
    var rj = Response.prototype.json;
    Response.prototype.json = function () { return rj.apply(this, arguments).then(function (o) { return clean(o); }); };
  }
  // Ucuz TV islemcileri VP9/AV1'i yazilimla cozer ve takilir; donanimin cozdugu H.264'e yonlendir.
  var bad = /vp0?8|vp0?9|av01|vp9\.2/i, MS = window.MediaSource;
  if (MS && MS.isTypeSupported) {
    var its = MS.isTypeSupported;
    MS.isTypeSupported = function (t) {
      if (bad.test(t)) return false;
      var f = /framerate=(\d+)/i.exec(t); if (f && +f[1] > 30) return false;
      var h = /height=(\d+)/i.exec(t); if (h && +h[1] > CAP) return false;
      return its.call(MS, t);
    };
  }
  var cpt = HTMLMediaElement.prototype.canPlayType;
  HTMLMediaElement.prototype.canPlayType = function (t) { return bad.test(t) ? '' : cpt.call(this, t); };
  var mc = navigator.mediaCapabilities;
  if (mc && mc.decodingInfo) { var di = mc.decodingInfo; mc.decodingInfo = function (c) { if (c && c.video && bad.test(c.video.contentType || '')) return Promise.resolve({ supported: false, smooth: false, powerEfficient: false }); return di.call(mc, c); }; }
  window.__perdeYt = 1;
})();
