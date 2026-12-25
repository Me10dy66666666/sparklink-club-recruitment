package com.sparklink.recruit.web;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ErrorPageService {

    public String render(HttpStatus status, String traceId) {
        boolean notFound = status == HttpStatus.NOT_FOUND;
        String code = String.valueOf(status.value());
        String title = notFound ? "这条招新路线走丢了" : "舞台灯光短暂熄了一下";
        String lead = notFound
                ? "页面可能被搬去了别的招新摊位，或者链接写得不太对。"
                : "服务器刚刚走神了，这次意外已经被记录，稍后再试一次吧。";
        String safeTrace = traceId == null || traceId.isBlank() ? "-" : escapeHtml(traceId);
        String stamp = notFound ? "STRAY\nROUTE" : "STAGE\nFRIGHT";
        return """
                <!DOCTYPE html>
                <html lang="zh-CN">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>%s · 星火招新</title>
                    <link rel="stylesheet" href="/error.css">
                </head>
                <body>
                    <main class="error-shell">
                        <section class="error-card">
                            <div class="error-art" aria-hidden="true">
                                <span class="error-code">%s</span>
                                <span class="error-stamp">%s</span>
                            </div>
                            <div class="error-copy">
                                <p class="error-kicker">SPARKLINK · ERROR PAGE</p>
                                <h1>%s</h1>
                                <p class="error-lead">%s</p>
                                <p class="error-trace">追踪编号：<code>%s</code></p>
                                <div class="error-actions">
                                    <a class="error-btn error-btn-primary" href="/">回到首页</a>
                                    <a class="error-btn" href="/#/recruitments">看看招新岗位</a>
                                </div>
                            </div>
                        </section>
                    </main>
                </body>
                </html>
                """.formatted(code, code, stamp, title, lead, safeTrace);
    }

    private String escapeHtml(String input) {
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
