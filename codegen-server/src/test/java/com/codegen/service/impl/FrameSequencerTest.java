package com.codegen.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** V10.9 视觉交付帧编排内核单测 */
class FrameSequencerTest {

    private static final List<FrameSequencer.Step> STEPS = List.of(
            new FrameSequencer.Step("/login", "登录页"),
            new FrameSequencer.Step("/gen/table", "数据建模页"),
            new FrameSequencer.Step("/gen/output", "交付输出页"));

    @Test
    @DisplayName("SHA-256 口径：64 位小写十六进制，可复现")
    void sha256Stable() {
        String a = FrameSequencer.sha256("hello");
        assertEquals(64, a.length());
        assertTrue(a.matches("[0-9a-f]+"));
        assertEquals(a, FrameSequencer.sha256("hello"));
        assertNotEquals(a, FrameSequencer.sha256("hellp"));
    }

    @Test
    @DisplayName("帧摘要口径与基线种子一致: v10.9-baseline-frame-1:/login:登录页")
    void frameDigestMatchesSeed() {
        String d = FrameSequencer.frameDigest("v10.9-baseline", 1, "/login", "登录页");
        assertEquals("4505cb141569f83e561055a702e2c1bb068954aaf369241c07d2ab802368cc4f", d);
    }

    @Test
    @DisplayName("可复现：同输入两次渲染帧摘要、清单摘要、签名完全一致")
    void reproducible() {
        FrameSequencer.RenderResult a = FrameSequencer.render(STEPS, "v10.9-baseline", null, true);
        FrameSequencer.RenderResult b = FrameSequencer.render(STEPS, "v10.9-baseline", null, true);
        assertTrue(a.reproducible());
        assertEquals(a.manifestDigest(), b.manifestDigest());
        for (int i = 0; i < a.frames().size(); i++) {
            assertEquals(a.frames().get(i).digest(), b.frames().get(i).digest());
        }
        assertEquals(a.signature().signature(), b.signature().signature());
    }

    @Test
    @DisplayName("签名与验签：SHA-256:<manifest> 验签通过；篡改签名验签失败")
    void signAndVerify() {
        FrameSequencer.RenderResult r = FrameSequencer.render(STEPS, "v10.9-baseline", null, false);
        assertTrue(r.signature().algo().equals("SHA-256"));
        assertEquals("SHA-256:" + r.manifestDigest(), r.signature().signature());
        assertTrue(FrameSequencer.verify(r.manifestDigest(), r.signature().signature()));
        assertFalse(FrameSequencer.verify(r.manifestDigest(), "SHA-256:tampered"));
    }

    @Test
    @DisplayName("基线比对：同步骤同种子 0 差异；改页面描述 → 差异帧可定位")
    void baselineDiff() {
        FrameSequencer.RenderResult base = FrameSequencer.render(STEPS, "v10.9-baseline", null, false);
        FrameSequencer.RenderResult same = FrameSequencer.render(STEPS, "v10.9-baseline", base.frames(), false);
        assertEquals(0, same.diffFrames());
        assertTrue(same.diffs().isEmpty());

        List<FrameSequencer.Step> changed = List.of(
                STEPS.get(0), new FrameSequencer.Step("/gen/table", "数据建模页-改"), STEPS.get(2));
        FrameSequencer.RenderResult diff = FrameSequencer.render(changed, "v10.9-baseline", base.frames(), false);
        assertEquals(1, diff.diffFrames());
        assertEquals(2, diff.diffs().get(0).frameNo(), "差异应定位在第2帧");
        assertEquals(base.frames().get(1).digest(), diff.diffs().get(0).baselineDigest());
    }

    @Test
    @DisplayName("边界：空步骤抛异常")
    void emptyStepsRejected() {
        assertThrows(IllegalArgumentException.class, () -> FrameSequencer.render(List.of(), "s", null, false));
        assertThrows(IllegalArgumentException.class, () -> FrameSequencer.render(null, "s", null, false));
    }
}
