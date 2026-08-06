"""
Generate Android launcher PNG icons for MeshAid.
Creates all required mipmap densities with a mesh network design.
"""
import os
import math
from PIL import Image, ImageDraw

def draw_mesh_icon(size):
    """Draw a mesh network icon on a square canvas of the given size."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    
    # Background: dark navy circle
    margin = size * 0.04
    draw.ellipse(
        [margin, margin, size - margin, size - margin],
        fill=(13, 17, 23, 255)  # #0D1117
    )
    
    s = size
    
    # Define node positions (normalized to size)
    def pt(nx, ny):
        return (int(nx * s), int(ny * s))
    
    center = pt(0.5, 0.5)
    top_left = pt(0.26, 0.26)
    top_right = pt(0.74, 0.26)
    bot_left = pt(0.26, 0.74)
    bot_right = pt(0.74, 0.74)
    
    orange = (255, 152, 0, 255)  # #FF9800
    orange_dim = (255, 152, 0, 160)
    lw = max(1, int(s * 0.025))  # line width
    nr = max(2, int(s * 0.055))  # node radius
    cr = max(3, int(s * 0.082))  # center node radius
    
    # Draw connection lines
    lines = [
        (center, top_left),
        (center, top_right),
        (center, bot_left),
        (center, bot_right),
        (top_left, top_right),
        (bot_left, bot_right),
        (top_left, bot_left),
        (top_right, bot_right),
    ]
    for p1, p2 in lines:
        draw.line([p1, p2], fill=orange_dim, width=lw)
    
    # Draw corner nodes
    for node in [top_left, top_right, bot_left, bot_right]:
        x, y = node
        draw.ellipse(
            [x - nr, y - nr, x + nr, y + nr],
            fill=orange
        )
    
    # Draw center node (larger, brighter)
    cx, cy = center
    draw.ellipse(
        [cx - cr, cy - cr, cx + cr, cy + cr],
        fill=orange
    )
    
    # Draw signal waves (arc artefact) around center
    arc_color = (255, 152, 0, 120)
    arc_lw = max(1, int(s * 0.018))
    
    r1 = int(s * 0.18)
    r2 = int(s * 0.25)
    
    # Small arc (upper left quadrant)
    draw.arc(
        [cx - r1, cy - r1, cx + r1, cy + r1],
        start=180, end=270,
        fill=arc_color, width=arc_lw
    )
    
    # Larger arc
    draw.arc(
        [cx - r2, cy - r2, cx + r2, cy + r2],
        start=180, end=270,
        fill=(255, 152, 0, 70), width=arc_lw
    )
    
    return img


# Mipmap density sizes (px)
DENSITIES = {
    "mipmap-mdpi":    48,
    "mipmap-hdpi":    72,
    "mipmap-xhdpi":   96,
    "mipmap-xxhdpi":  144,
    "mipmap-xxxhdpi": 192,
}

base_res = r"c:\Users\ushir\OneDrive\Desktop\mesh_nerworking\MeshAid\app\src\main\res"

for density, size in DENSITIES.items():
    folder = os.path.join(base_res, density)
    os.makedirs(folder, exist_ok=True)
    
    icon = draw_mesh_icon(size)
    
    # Save ic_launcher.png
    icon.save(os.path.join(folder, "ic_launcher.png"), "PNG")
    # Save ic_launcher_round.png (same image for MVP)
    icon.save(os.path.join(folder, "ic_launcher_round.png"), "PNG")
    
    print(f"Created {density}/ic_launcher.png ({size}x{size})")

print("\nAll launcher icons created successfully!")
