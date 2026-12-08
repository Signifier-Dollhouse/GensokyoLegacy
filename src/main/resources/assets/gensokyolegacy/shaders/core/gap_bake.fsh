#version 150

#moj_import <gensokyolegacy:gap_field.glsl>

out vec4 fragColor;

uniform vec2 ScreenSize;

// one seed for the whole screen, because the bake is shared by every portal on it
const float BAKE_SEED = 0.25;

/**
 * Bakes the portal field into a screen-sized texture. The portal shader addresses the field by the
 * fragment's screen position, so a full-screen pass can precompute it for the render types a pack knows.
 */
void main() {
    // gap_portal.fsh uses (ndc.x + 1) / 2 across and the same over the aspect down, which is the
    // fragment position over the width on both axes
    vec2 p = gl_FragCoord.xy / ScreenSize.x;
    vec3 field = gapField(p, BAKE_SEED);
    if (max(field.r, max(field.g, field.b)) <= 0.0) {
        // stay transparent, so the cutout render type discards the pixel and the dark back shows
        discard;
    }
    fragColor = vec4(field, 1.0);
}
