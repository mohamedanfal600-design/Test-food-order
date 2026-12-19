package com.example.webview

import com.example.data.AppSettings
import org.json.JSONArray
import org.json.JSONObject

object OrderDetectorScript {
    fun buildInjectionScript(settings: AppSettings, permissionGranted: Boolean): String {
        val keywordsArray = JSONArray()
        settings.orderKeywords
            .split(',')
            .map { it.trim().lowercase() }
            .filter { it.length >= 3 }
            .forEach { keywordsArray.put(it) }

        val configJson = JSONObject().apply {
            put("webBridge", settings.webNotificationBridgeEnabled)
            put("domWatch", settings.domOrderWatchEnabled)
            put("audioWatch", settings.audioBellWatchEnabled)
            put("titleWatch", settings.titleWatchEnabled)
            put("permissionGranted", permissionGranted)
            put("keywords", keywordsArray)
        }.toString()

        return """
        (function() {
          var cfg = $configJson;
          window.__anfalOrderConfig = cfg;
          if (typeof window.AndroidOrderBridge === 'undefined') return;

          function sendAlert(title, body, source) {
            try {
              window.AndroidOrderBridge.showOrderNotification(
                String(title || 'New Food Order'),
                String(body || 'Check your shop portal for order details.'),
                String(source || 'web'),
                window.location.href || ''
              );
            } catch (e) {}
          }

          if (!window.__anfalHooksInstalled) {
            window.__anfalHooksInstalled = true;
            window.__anfalStartTime = Date.now();
            window.__anfalLastAudio = 0;
            window.__anfalLastDom = 0;
            window.__anfalLastTitle = document.title || '';
            window.__anfalSeenSnippets = Object.create(null);

            // 1. Web Notification API bridge
            var NativeNotification = window.Notification;
            function BridgedNotification(title, options) {
              var c = window.__anfalOrderConfig || cfg;
              var opts = options || {};
              if (c.webBridge) {
                sendAlert(title, opts.body || '', 'web');
              }
              this.title = title;
              this.body = opts.body || '';
              this.close = function() {};
              this.onclick = null;
            }
            BridgedNotification.requestPermission = function(cb) {
              var c = window.__anfalOrderConfig || cfg;
              var result = c.permissionGranted ? 'granted' : 'denied';
              if (typeof cb === 'function') cb(result);
              return Promise.resolve(result);
            };
            Object.defineProperty(BridgedNotification, 'permission', {
              get: function() {
                var c = window.__anfalOrderConfig || cfg;
                return c.permissionGranted ? 'granted' : 'denied';
              }
            });
            try {
              if (cfg.webBridge) {
                window.Notification = BridgedNotification;
              }
            } catch (e) {
              if (NativeNotification) window.Notification = NativeNotification;
            }

            // ServiceWorker showNotification bridge
            if (window.ServiceWorkerRegistration && ServiceWorkerRegistration.prototype.showNotification) {
              var origShow = ServiceWorkerRegistration.prototype.showNotification;
              ServiceWorkerRegistration.prototype.showNotification = function(title, options) {
                var c = window.__anfalOrderConfig || cfg;
                if (c.webBridge) {
                  sendAlert(title, (options && options.body) || '', 'web');
                }
                return origShow.apply(this, arguments).catch(function() {});
              };
            }

            // 2. HTML5 Audio bell watcher
            if (window.HTMLMediaElement && HTMLMediaElement.prototype.play) {
              var origPlay = HTMLMediaElement.prototype.play;
              HTMLMediaElement.prototype.play = function() {
                try {
                  var c = window.__anfalOrderConfig || cfg;
                  var now = Date.now();
                  if (c.audioWatch && now - window.__anfalStartTime > 2500 && now - window.__anfalLastAudio > 6000) {
                    window.__anfalLastAudio = now;
                    sendAlert('Food Order Sound Alert', 'Your shop portal played an order bell sound. Tap to view.', 'audio');
                  }
                } catch (e) {}
                return origPlay.apply(this, arguments);
              };
            }

            // 3. Page title watcher
            function checkTitle() {
              try {
                var c = window.__anfalOrderConfig || cfg;
                if (!c.titleWatch) return;
                var t = (document.title || '').trim();
                if (!t || t === window.__anfalLastTitle) return;
                window.__anfalLastTitle = t;
                if (Date.now() - window.__anfalStartTime < 2500) return;
                var lower = t.toLowerCase();
                var hasBadge = /\(\s*[1-9]\d*\s*\)/.test(t);
                var matched = (c.keywords || []).some(function(k) { return lower.indexOf(k) !== -1; });
                if (hasBadge || matched || lower.indexOf('order') !== -1) {
                  sendAlert('New Order Update', t, 'title');
                }
              } catch (e) {}
            }
            var titleEl = document.querySelector('title');
            if (titleEl && window.MutationObserver) {
              new MutationObserver(checkTitle).observe(titleEl, { childList: true, characterData: true, subtree: true });
            }

            // 4. DOM text watcher for newly added order cards/toasts
            function scanNodeText(node) {
              try {
                var c = window.__anfalOrderConfig || cfg;
                if (!c.domWatch) return;
                var now = Date.now();
                if (now - window.__anfalStartTime < 3500) return;
                if (now - window.__anfalLastDom < 3500) return;
                if (!node || node.nodeType !== 1) return;
                var text = (node.innerText || node.textContent || '').replace(/\s+/g, ' ').trim();
                if (!text || text.length < 4 || text.length > 260) return;
                var lower = text.toLowerCase();
                var matchedKw = null;
                var kws = c.keywords || [];
                for (var i = 0; i < kws.length; i++) {
                  if (lower.indexOf(kws[i]) !== -1) {
                    matchedKw = kws[i];
                    break;
                  }
                }
                if (!matchedKw) return;
                var key = lower.slice(0, 80);
                var lastSeen = window.__anfalSeenSnippets[key] || 0;
                if (now - lastSeen < 30000) return;
                window.__anfalSeenSnippets[key] = now;
                window.__anfalLastDom = now;
                sendAlert('Incoming Food Order', text.slice(0, 180), 'dom');
              } catch (e) {}
            }
            if (document.body && window.MutationObserver) {
              new MutationObserver(function(mutations) {
                for (var i = 0; i < mutations.length; i++) {
                  var added = mutations[i].addedNodes;
                  if (!added) continue;
                  for (var j = 0; j < added.length; j++) {
                    scanNodeText(added[j]);
                  }
                }
              }).observe(document.body, { childList: true, subtree: true });
            }
          }
        })();
        """.trimIndent()
    }
}
