// EventSphere Interactive 3D Venue Explorer (Self-contained isometric/3D canvas engine
// with layer toggles and clickable hotspots, plus optional Three.js GLB notice)
(function () {
    const canvas = document.getElementById("scene-canvas");
    const ctx = canvas.getContext("2d");
    const titleEl = document.getElementById("venue-title");
    const infoEl = document.getElementById("hotspot-info");
    const statusEl = document.getElementById("layer-status");

    let layers = { SEATING: true, STAGE: true, DINING: true };
    let hotspots = [];
    let angle = 0.65;
    let zoom = 1.0;
    let dragging = false;
    let lastX = 0;

    function resize() {
        canvas.width = window.innerWidth;
        canvas.height = window.innerHeight;
        draw();
    }
    window.addEventListener("resize", resize);

    canvas.addEventListener("mousedown", (e) => {
        dragging = true;
        lastX = e.clientX;
        checkHotspotClick(e.clientX, e.clientY);
    });
    window.addEventListener("mouseup", () => dragging = false);
    window.addEventListener("mousemove", (e) => {
        if (!dragging) return;
        angle += (e.clientX - lastX) * 0.01;
        lastX = e.clientX;
        draw();
    });
    canvas.addEventListener("wheel", (e) => {
        e.preventDefault();
        zoom = Math.max(0.5, Math.min(2.0, zoom - e.deltaY * 0.001));
        draw();
    }, { passive: false });

    function project(x, y, z) {
        const cos = Math.cos(angle), sin = Math.sin(angle);
        const rx = x * cos - z * sin;
        const rz = x * sin + z * cos;
        const scale = 28 * zoom;
        const cx = canvas.width / 2;
        const cy = canvas.height / 2 + 30;
        return {
            x: cx + rx * scale,
            y: cy + (rz * 0.55 - y) * scale
        };
    }

    function drawBox(x, y, z, w, h, d, color, label) {
        const corners = [
            project(x - w/2, y, z - d/2),
            project(x + w/2, y, z - d/2),
            project(x + w/2, y, z + d/2),
            project(x - w/2, y, z + d/2),
            project(x - w/2, y + h, z - d/2),
            project(x + w/2, y + h, z - d/2),
            project(x + w/2, y + h, z + d/2),
            project(x - w/2, y + h, z + d/2)
        ];
        ctx.fillStyle = color;
        ctx.strokeStyle = "#1e293b";
        ctx.lineWidth = 1.2;

        ctx.beginPath();
        ctx.moveTo(corners[4].x, corners[4].y);
        ctx.lineTo(corners[5].x, corners[5].y);
        ctx.lineTo(corners[6].x, corners[6].y);
        ctx.lineTo(corners[7].x, corners[7].y);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();

        if (label) {
            const center = project(x, y + h + 0.3, z);
            ctx.fillStyle = "#f8fafc";
            ctx.font = "11px Segoe UI, sans-serif";
            ctx.textAlign = "center";
            ctx.fillText(label, center.x, center.y);
        }
    }

    function draw() {
        ctx.clearRect(0, 0, canvas.width, canvas.height);

        // Floor grid
        drawBox(0, -0.2, 0, 14, 0.2, 10, "#1e293b", "");

        if (layers.STAGE) {
            drawBox(0, 0, -3.5, 6, 0.8, 2.2, "#6366f1", "Main Stage");
        }
        if (layers.SEATING) {
            for (let row = -1; row <= 1.5; row += 1.2) {
                for (let col = -3.5; col <= 3.5; col += 2.3) {
                    drawBox(col, 0, row, 1.5, 0.4, 0.8, "#0ea5e9", "");
                }
            }
        }
        if (layers.DINING) {
            drawBox(-4.5, 0, 3.2, 2.2, 0.5, 1.6, "#10b981", "Dining Area A");
            drawBox(4.5, 0, 3.2, 2.2, 0.5, 1.6, "#10b981", "Dining Area B");
        }

        // Hotspots
        hotspots.forEach((h) => {
            const layerName = (h.layer || "SEATING").toUpperCase();
            if (!layers[layerName]) return;
            const p = project(h.x || 0, (h.y || 0) + 1.0, h.z || 0);
            h._screenX = p.x;
            h._screenY = p.y;
            ctx.beginPath();
            ctx.arc(p.x, p.y, 7, 0, Math.PI * 2);
            ctx.fillStyle = "#f59e0b";
            ctx.fill();
            ctx.strokeStyle = "#ffffff";
            ctx.lineWidth = 2;
            ctx.stroke();

            ctx.fillStyle = "#fef3c7";
            ctx.font = "bold 11px Segoe UI, sans-serif";
            ctx.textAlign = "center";
            ctx.fillText(h.label, p.x, p.y - 12);
        });
    }

    function checkHotspotClick(mx, my) {
        for (const h of hotspots) {
            if (h._screenX == null) continue;
            const dx = mx - h._screenX;
            const dy = my - h._screenY;
            if (dx * dx + dy * dy <= 144) {
                infoEl.innerHTML = "<strong>" + h.label + "</strong> (" + (h.layer || "SEATING") + ")<br>" + (h.description || "No description");
                return;
            }
        }
    }

    window.loadEventSphereVenue = function (name, modelUrl, hsList) {
        titleEl.textContent = "3D Explorer: " + name + (modelUrl ? " [" + modelUrl + "]" : " (Interactive Floorplan)");
        hotspots = Array.isArray(hsList) ? hsList : [];
        draw();
    };

    window.toggleVenueLayer = function (layer, visible) {
        layers[layer.toUpperCase()] = !!visible;
        const active = Object.keys(layers).filter((k) => layers[k]).join(" | ");
        statusEl.textContent = "Layers: " + (active || "None");
        draw();
    };

    resize();
})();
