(function() {
    "use strict";

    const root = document.documentElement;
    const themeKey = "gearvault_theme";
    const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");

    /* ------------------------------------------------------------------
       Shared search state (top-bar search box filters the page content)
       ------------------------------------------------------------------ */
    const searchState = { term: "" };

    function matchesSearch(element) {
        return !searchState.term || element.textContent.toLowerCase().indexOf(searchState.term) !== -1;
    }

    function initThemeToggle() {
        const button = document.getElementById("gearvaultThemeToggle");
        if (!button) return;

        function applyTheme(theme) {
            const light = theme === "light";
            const label = light ? "Switch to dark mode" : "Switch to light mode";
            root.dataset.theme = light ? "light" : "dark";
            button.setAttribute("aria-label", label);
            button.title = label;
        }

        let savedTheme = root.dataset.theme;
        try {
            savedTheme = localStorage.getItem(themeKey) || savedTheme;
        } catch (error) {
            // Use the theme set by the page.
        }
        applyTheme(savedTheme);

        button.addEventListener("click", function() {
            const nextTheme = root.dataset.theme === "light" ? "dark" : "light";
            // Freeze per-element transitions for one moment so the whole page flips in a single paint.
            root.classList.add("theme-switching");
            applyTheme(nextTheme);
            window.setTimeout(function() { root.classList.remove("theme-switching"); }, 60);

            try {
                localStorage.setItem(themeKey, nextTheme);
            } catch (error) {
                // The selected theme still applies to the current page.
            }
        });

        window.addEventListener("storage", function(event) {
            if (event.key === themeKey) applyTheme(event.newValue);
        });
    }

	function initGlassHoverGlow() {
	    if (!window.matchMedia("(hover: hover)").matches) return;

	    var active = null;
	    var bounds = null;
	    var nextX = 0;
	    var nextY = 0;
	    var queued = false;

	    function paint() {
	        queued = false;
	        if (!active || !bounds) return;
	        var x = ((nextX - bounds.left) / bounds.width * 100).toFixed(1) + "%";
	        var y = ((nextY - bounds.top) / bounds.height * 100).toFixed(1) + "%";
	        active.style.setProperty("--mouse-x", x);
	        active.style.setProperty("--mouse-y", y);
	    }

	    document.addEventListener("pointermove", function(event) {
	        var panel = event.target.closest ? event.target.closest(".glass-panel") : null;
	        if (!panel || event.target.closest(".gv-topbar, .co-header, .portal-topbar")) {
	            active = null;
	            bounds = null;
	            return;
	        }
	        if (panel !== active) {
	            active = panel;
	            bounds = panel.getBoundingClientRect();
	        }
	        nextX = event.clientX;
	        nextY = event.clientY;
	        if (!queued) {
	            queued = true;
	            window.requestAnimationFrame(paint);
	        }
	    }, { passive: true });
	}

    function initRoleSwitch() {
        const group = document.querySelector(".role-switch");
        const roleInput = document.getElementById("roleInput");
        if (!group || !roleInput || !roleInput.form) return;

        const buttons = group.querySelectorAll(".role-btn[data-role]");
        const label = document.getElementById("userIdentifierLabel");
        const username = document.getElementById("username");
        const hint = document.getElementById("organizerAvailability");
        const submit = roleInput.form.querySelector("button[type=submit]");

        function applyRole(role) {
            const organizer = role === "ORGANIZER";

            group.dataset.active = role;
            roleInput.value = role;

            buttons.forEach(function(option) {
                const selected = option.dataset.role === role;
                option.classList.toggle("active", selected);
                option.setAttribute("aria-pressed", String(selected));
            });

            if (label) {
                label.textContent = organizer ? "Organizer name or email" : "Coordinator name or email";
            }
            if (username) {
                username.placeholder = organizer ? "Your organizer name or email" : "Campus Admin";
            }
            if (hint) {
                hint.hidden = !organizer;
            }
            if (submit) {
                submit.innerHTML = organizer
                    ? "Open Club Workspace &rarr;"
                    : "Access Command Dashboard &rarr;";
            }
        }

        buttons.forEach(function(button) {
            button.addEventListener("click", function() {
                applyRole(button.dataset.role);
            });
        });

        applyRole(roleInput.value === "ORGANIZER" ? "ORGANIZER" : "COORDINATOR");
    }

    /* ------------------------------------------------------------------
       Page-loading transition for links and forms that ask for it
       ------------------------------------------------------------------ */
    function initPageLoading() {
        const status = document.querySelector("[data-loading-status]");
        const text = document.querySelector("[data-loading-text]");
        if (!status || !text) return;

        let pendingForm = null;
        let timer;

        function resetLoader() {
            window.clearTimeout(timer);
            if (pendingForm) pendingForm.removeAttribute("aria-busy");
            pendingForm = null;
            root.classList.remove("is-navigating");
            status.textContent = "";
        }

        function showLoader(message) {
            text.textContent = message;
            status.textContent = message;
            root.classList.add("is-navigating");
        }

        window.addEventListener("pageshow", resetLoader);

        document.querySelectorAll("a[data-loading-message]").forEach(function(link) {
            link.addEventListener("click", function(event) {
                if (event.defaultPrevented || event.button !== 0
                    || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey
                    || link.hasAttribute("download")
                    || (link.target && link.target !== "_self")) {
                    return;
                }

                const destination = new URL(link.href);
                const samePage = destination.pathname === window.location.pathname
                    && destination.search === window.location.search;

                if (destination.origin !== window.location.origin
                    || (samePage && destination.hash)) {
                    return;
                }

                event.preventDefault();
                if (root.classList.contains("is-navigating")) return;

                showLoader(link.dataset.loadingMessage);
                timer = window.setTimeout(function() {
                    window.location.assign(destination.href);
                }, reducedMotion.matches ? 0 : 120);
            });
        });

        document.querySelectorAll("form[data-loading-message]").forEach(function(form) {
            form.addEventListener("submit", function(event) {
                if (event.defaultPrevented) return;
                event.preventDefault();
                if (pendingForm) return;

                pendingForm = form;
                form.setAttribute("aria-busy", "true");
                showLoader(form.dataset.loadingMessage);

                // Submitting from script drops the clicked button's name/value, so copy it.
                const submitter = event.submitter;
                if (submitter && submitter.name) {
                    const extra = document.createElement("input");
                    extra.type = "hidden";
                    extra.name = submitter.name;
                    extra.value = submitter.value;
                    form.appendChild(extra);
                }

                timer = window.setTimeout(function() {
                    HTMLFormElement.prototype.submit.call(form);
                }, reducedMotion.matches ? 0 : 140);
            });
        });
    }

    function initAmbientCanvas() {
        const canvas = document.getElementById("mercuryCanvas");
        if (!canvas) return;

        const ctx = canvas.getContext("2d");
        if (!ctx) return;

        const motion = window.matchMedia("(prefers-reduced-motion: reduce)");
        const layers = [
            {
                y: .28, amplitude: 34, frequency: .0022, speed: .9, phase: .4,
                dark: ["rgba(38,42,52,.58)", "rgba(18,20,26,.88)"],
                light: ["rgba(148,163,184,.34)", "rgba(219,228,240,.65)"]
            },
            {
                y: .45, amplitude: 46, frequency: .0018, speed: -.7, phase: 2.1,
                dark: ["rgba(44,46,38,.55)", "rgba(16,18,22,.92)"],
                light: ["rgba(186,198,214,.38)", "rgba(226,234,244,.72)"]
            },
            {
                y: .63, amplitude: 38, frequency: .0025, speed: 1, phase: 4,
                dark: ["rgba(34,37,45,.62)", "rgba(12,14,18,.95)"],
                light: ["rgba(165,180,201,.40)", "rgba(232,239,247,.80)"]
            },
            {
                y: .80, amplitude: 28, frequency: .0020, speed: -.6, phase: 5.2,
                dark: ["rgba(28,31,38,.68)", "#0a0b0e"],
                light: ["rgba(148,163,184,.42)", "rgba(223,231,241,.90)"]
            }
        ];

        let width = 0;
        let height = 0;
        let frame = null;
        let time = 0;
        let lastDraw = 0;
        const frameGap = 1000 / 30;   // 30fps is plenty for slow waves and halves the blur work behind the glass

        function render(now) {
            frame = null;
            if (now && now - lastDraw < frameGap) {
                frame = window.requestAnimationFrame(render);
                return;
            }
            lastDraw = now || 0;
            time += .014;

            const light = document.documentElement.dataset.theme === "light";
            const base = light ? "#e9eff6" : "#0a0b0e";

            ctx.fillStyle = base;
            ctx.fillRect(0, 0, width, height);

            for (const layer of layers) {
                const center = height * layer.y;
                const colors = light ? layer.light : layer.dark;
                const gradient = ctx.createLinearGradient(
                    0, center - layer.amplitude * 1.5, 0, height
                );
                gradient.addColorStop(0, colors[0]);
                gradient.addColorStop(.55, colors[1]);
                gradient.addColorStop(1, base);

                ctx.beginPath();
                ctx.moveTo(0, height);

                for (let x = 0;x <= width + 32;x += 32) {
                    const primary = Math.sin(
                        x * layer.frequency + time * layer.speed + layer.phase
                    );
                    const secondary = Math.cos(
                        x * layer.frequency * .55 - time * layer.speed * .7
                    );
                    ctx.lineTo(x, center + (primary * .72 + secondary * .28) * layer.amplitude);
                }

                ctx.lineTo(width, height);
                ctx.closePath();
                ctx.fillStyle = gradient;
                ctx.fill();
            }

            if (!motion.matches && !document.hidden
                && !document.documentElement.classList.contains("is-navigating")) {
                frame = window.requestAnimationFrame(render);
            }
        }

        function redraw() {
            if (frame !== null) {
                window.cancelAnimationFrame(frame);
            }
            render();
        }

        function resize() {
            // The waves are soft gradients, so a half-resolution canvas looks identical and costs a quarter.
            const ratio = 0.5;
            width = canvas.clientWidth || window.innerWidth;
            height = canvas.clientHeight || window.innerHeight;
            canvas.width = Math.floor(width * ratio);
            canvas.height = Math.floor(height * ratio);
            ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
            redraw();
        }

        resize();
        window.addEventListener("resize", resize);
        document.addEventListener("visibilitychange", redraw);
        window.addEventListener("pageshow", redraw);
        motion.addEventListener("change", redraw);

        const themeToggle = document.getElementById("gearvaultThemeToggle");
        if (themeToggle) {
            themeToggle.addEventListener("click", redraw);
        }
    }

    /* ------------------------------------------------------------------
       Show / hide password buttons
       ------------------------------------------------------------------ */
    function initPasswordToggles() {
        document.querySelectorAll("[data-toggle-password]").forEach(function(button) {
            const input = document.getElementById(button.getAttribute("data-toggle-password"));
            if (!input) return;

            button.hidden = false;
            button.addEventListener("click", function() {
                const reveal = input.type === "password";
                input.type = reveal ? "text" : "password";
                button.textContent = reveal ? "Hide" : "Show";
                button.setAttribute("aria-pressed", String(reveal));
            });
        });
    }

    /* Live strength meter + confirmation check on the change-password page */
    function initPasswordStrength() {
        const form = document.querySelector("[data-password-form]");
        if (!form) return;

        const next = form.querySelector("[name=newPassword]");
        const confirm = form.querySelector("[name=confirmPassword]");
        const meter = form.querySelector("[data-strength]");
        const label = form.querySelector("[data-strength-label]");
        if (!next || !confirm) return;

        function score(value) {
            let points = 0;
            if (value.length >= 12) points++;
            if (value.length >= 16) points++;
            if (/[a-z]/.test(value) && /[A-Z]/.test(value)) points++;
            if (/\d/.test(value) && /[^A-Za-z0-9]/.test(value)) points++;
            return value.length === 0 ? 0 : Math.max(1, points);
        }

        function update() {
            const points = score(next.value);
            const names = ["", "Weak", "Fair", "Good", "Strong"];
            if (meter) meter.dataset.level = String(points);
            if (label) label.textContent = next.value ? names[points] : "At least 12 characters";

            confirm.setCustomValidity(confirm.value && confirm.value !== next.value
                ? "The two passwords do not match." : "");
        }

        next.addEventListener("input", update);
        confirm.addEventListener("input", update);
        update();
    }

    /* ------------------------------------------------------------------
       One confirmation dialog for every "post this action" button
       ------------------------------------------------------------------ */
    function initConfirmDialog() {
        const dialog = document.getElementById("gvConfirmDialog");
        const form = document.getElementById("gvConfirmForm");
        if (!dialog || !form || typeof dialog.showModal !== "function") return;

        const title = document.getElementById("gvConfirmTitle");
        const message = document.getElementById("gvConfirmMessage");
        const fields = document.getElementById("gvConfirmFields");
        const noteWrap = document.getElementById("gvConfirmNoteWrap");
        const noteLabel = document.getElementById("gvConfirmNoteLabel");
        const note = document.getElementById("gvConfirmNote");
        const passWrap = document.getElementById("gvConfirmPasswordWrap");
        const pass = document.getElementById("gvConfirmPassword");
        const cancel = document.getElementById("gvConfirmCancel");
        const submit = document.getElementById("gvConfirmSubmit");

        function addField(name, value) {
            const input = document.createElement("input");
            input.type = "hidden";
            input.name = name;
            input.value = value;
            fields.appendChild(input);
        }

        document.querySelectorAll("[data-confirm]").forEach(function(button) {
            button.addEventListener("click", function() {
                if (dialog.open) return;

                const data = button.dataset;
                fields.textContent = "";

                Object.keys(data).forEach(function(key) {
                    if (key.length > 4 && key.indexOf("post") === 0 && key !== "postUrl") {
                        const name = key.charAt(4).toLowerCase() + key.slice(5);
                        addField(name, data[key]);
                    }
                });

                form.action = data.postUrl || window.location.pathname;
                title.textContent = data.confirmTitle || "Please confirm";
                message.textContent = data.confirm;

                submit.textContent = data.confirmLabel || "Confirm";
                submit.className = "co-button co-button-" + (data.confirmTone || "primary");

                const needsNote = data.confirmNote === "required" || data.confirmNote === "optional";
                noteWrap.hidden = !needsNote;
                note.disabled = !needsNote;
                note.required = data.confirmNote === "required";
                note.value = "";
                noteLabel.textContent = data.confirmNoteLabel || "Note";
                note.placeholder = data.confirmNotePlaceholder || "";

                const needsPassword = data.confirmPassword === "true";
                passWrap.hidden = !needsPassword;
                pass.disabled = !needsPassword;
                pass.required = needsPassword;
                pass.value = "";

                dialog.showModal();
                if (needsNote) note.focus();
                else if (needsPassword) pass.focus();
                else cancel.focus();
            });
        });

        cancel.addEventListener("click", function() {
            dialog.close();
        });

        dialog.addEventListener("click", function(event) {
            if (event.target === dialog) dialog.close();
        });

        dialog.addEventListener("close", function() {
            fields.textContent = "";
            note.value = "";
            pass.value = "";
        });
    }

    /* Return dialog on the issue & return desk */
    function initReturnDialog() {
        const dialog = document.getElementById("gvReturnDialog");
        if (!dialog || typeof dialog.showModal !== "function") return;

        const idField = dialog.querySelector("[name=id]");
        const subject = document.getElementById("gvReturnSubject");
        const condition = dialog.querySelector("[name=condition]");
        const notes = dialog.querySelector("[name=notes]");

        document.querySelectorAll("[data-return-open]").forEach(function(button) {
            button.addEventListener("click", function() {
                idField.value = button.dataset.returnId;
                subject.textContent = button.dataset.returnSubject || "";
                condition.value = "GOOD";
                notes.value = "";
                dialog.showModal();
                condition.focus();
            });
        });

        dialog.querySelector("[data-dialog-cancel]").addEventListener("click", function() {
            dialog.close();
        });

        dialog.addEventListener("click", function(event) {
            if (event.target === dialog) dialog.close();
        });
    }

    /* ------------------------------------------------------------------
       Filter chips + "show more" + search for table panels
       <section data-queue="3"> ... rows: tr[data-status] ... </section>
       ------------------------------------------------------------------ */
    const queueRefreshers = [];

    function initQueues() {
        document.querySelectorAll("[data-queue]").forEach(function(panel) {
            const rows = Array.prototype.slice.call(panel.querySelectorAll("[data-status]"))
                .filter(function(element) { return !element.hasAttribute("data-filter"); });
            const chips = panel.querySelectorAll("[data-filter]");
            const toggle = panel.querySelector("[data-queue-toggle]");
            const toggleText = panel.querySelector("[data-queue-toggle-text]");
            const label = panel.querySelector("[data-queue-label]");
            const empty = panel.querySelector("[data-queue-empty]");
            const footer = panel.querySelector("[data-queue-footer]");
            const noun = panel.dataset.queueNoun || "items";
            const limit = parseInt(panel.dataset.queue, 10) || 0;

            let filter = "ALL";
            let expanded = false;

            function refresh() {
                const matching = rows.filter(function(row) {
                    return (filter === "ALL" || row.dataset.status === filter) && matchesSearch(row);
                });
                const visible = (expanded || !limit) ? matching : matching.slice(0, limit);

                rows.forEach(function(row) {
                    row.hidden = visible.indexOf(row) === -1;
                });

                if (empty) empty.hidden = matching.length > 0;
                if (label) {
                    label.textContent = "Showing " + visible.length + " of " + matching.length + " " + noun;
                }
                if (toggle) {
                    const extra = matching.length - limit;
                    toggle.hidden = !limit || matching.length <= limit;
                    toggle.setAttribute("aria-expanded", String(expanded));
                    if (toggleText) {
                        toggleText.textContent = expanded ? "Show Less" : "Show More (+" + extra + ")";
                    }
                }
                if (footer) {
                    footer.hidden = !label && (!toggle || toggle.hidden);
                }
            }

            chips.forEach(function(chip) {
                chip.addEventListener("click", function() {
                    filter = chip.dataset.filter;
                    expanded = false;
                    chips.forEach(function(other) {
                        other.classList.toggle("active", other === chip);
                        other.setAttribute("aria-pressed", String(other === chip));
                    });
                    refresh();
                });
            });

            if (toggle) {
                toggle.addEventListener("click", function() {
                    expanded = !expanded;
                    refresh();
                });
            }

            queueRefreshers.push(refresh);
            refresh();
        });
    }

    function initSearch() {
        const input = document.getElementById("vaultSearchInput");
        if (!input) return;

        input.addEventListener("input", function() {
            searchState.term = input.value.trim().toLowerCase();

            document.querySelectorAll("[data-search-item]").forEach(function(item) {
                if (item.closest("[data-queue]")) return;
                item.hidden = !matchesSearch(item);
            });
            queueRefreshers.forEach(function(refresh) { refresh(); });

            const empty = document.querySelector("[data-search-empty]");
            if (empty) {
                const anyVisible = Array.prototype.some.call(
                    document.querySelectorAll("[data-search-item]"),
                    function(item) { return !item.hidden; });
                empty.hidden = anyVisible || !searchState.term;
            }
        });

        document.addEventListener("keydown", function(event) {
            if (event.key === "/" && document.activeElement
                && !/^(INPUT|TEXTAREA|SELECT)$/.test(document.activeElement.tagName)) {
                event.preventDefault();
                input.focus();
            }
        });
    }

    function initSidebarToggle() {
        const button = document.getElementById("sidebarToggleBtn");
        const sidebar = document.getElementById("gvSidebar");
        if (!button || !sidebar) return;

        button.addEventListener("click", function() {
            const open = sidebar.classList.toggle("open");
            button.setAttribute("aria-expanded", String(open));
        });
    }

    function initFlash() {
        document.querySelectorAll(".gv-flash").forEach(function(flash) {
            const close = flash.querySelector(".gv-flash-close");
            function dismiss() {
                flash.classList.add("leaving");
                window.setTimeout(function() { flash.remove(); }, 260);
            }
            if (close) close.addEventListener("click", dismiss);
            if (flash.classList.contains("ok")) window.setTimeout(dismiss, 8000);
        });
    }

    function initCountUp() {
        document.querySelectorAll("[data-count]").forEach(function(element) {
            const target = parseInt(element.dataset.count, 10);
            if (isNaN(target) || reducedMotion.matches || target === 0) return;

            const pad = element.dataset.pad === "true";
            const started = performance.now();
            const duration = 700;

            function format(value) {
                return pad && value < 10 ? "0" + value : String(value);
            }

            function tick(now) {
                const progress = Math.min(1, (now - started) / duration);
                const eased = 1 - Math.pow(1 - progress, 3);
                element.textContent = format(Math.round(target * eased));
                if (progress < 1) window.requestAnimationFrame(tick);
            }

            element.textContent = format(0);
            window.requestAnimationFrame(tick);
        });
    }

    /* ------------------------------------------------------------------
       Request form: sensible default times, validation and live availability
       ------------------------------------------------------------------ */
    function initRequestForm() {
        const form = document.querySelector("[data-request-form]");
        if (!form) return;

        const start = form.querySelector("[name=start]");
        const end = form.querySelector("[name=end]");
        const asset = form.querySelector("[name=equipmentId]");
        const hint = document.getElementById("availabilityHint");
        if (!start || !end || !asset) return;

        function pad(value) { return value < 10 ? "0" + value : String(value); }
        function toInput(date) {
            return date.getFullYear() + "-" + pad(date.getMonth() + 1) + "-" + pad(date.getDate())
                + "T" + pad(date.getHours()) + ":" + pad(date.getMinutes());
        }

        start.min = toInput(new Date(Date.now() - 5 * 60 * 1000));

        const options = Array.prototype.slice.call(asset.options);
        options.forEach(function(option) { option.dataset.label = option.textContent; });

        let requestToken = 0;

        function showHint(kind, message) {
            if (!hint) return;
            hint.className = "availability-hint " + kind;
            hint.textContent = message;
            hint.hidden = !message;
        }

        function validateWindow() {
            end.setCustomValidity(start.value && end.value && end.value <= start.value
                ? "The end time must be after the start time." : "");
        }

        function checkAvailability() {
            validateWindow();
            if (!start.value || !end.value || end.value <= start.value) {
                options.forEach(function(option) { option.textContent = option.dataset.label; });
                showHint("", "");
                return;
            }

            const token = ++requestToken;
            const url = form.dataset.availabilityUrl
                + "?format=json&start=" + encodeURIComponent(start.value)
                + "&end=" + encodeURIComponent(end.value);

            fetch(url, { credentials: "same-origin", headers: { "Accept": "application/json" } })
                .then(function(response) { return response.ok ? response.json() : []; })
                .then(function(list) {
                    if (token !== requestToken) return;
                    const states = {};
                    list.forEach(function(item) { states[String(item.id)] = item.state; });

                    options.forEach(function(option) {
                        const state = states[option.value];
                        option.textContent = option.dataset.label
                            + (state === "BOOKED" ? "  (booked in this slot)" : "");
                    });

                    const chosen = states[asset.value];
                    if (!asset.value) {
                        showHint("", "");
                    } else if (chosen === "BOOKED") {
                        showHint("warn", "This asset already has an approved booking in that slot. "
                            + "You can still submit, but the coordinator will flag the overlap. "
                            + "Pick a free asset to avoid delays.");
                    } else if (chosen === "FREE") {
                        showHint("ok", "Free in this slot. The coordinator still has to approve the request.");
                    } else {
                        showHint("", "");
                    }
                })
                .catch(function() { showHint("", ""); });
        }

        start.addEventListener("change", function() {
            if (start.value) {
                end.min = start.value;
                if (!end.value || end.value <= start.value) {
                    const base = new Date(start.value);
                    base.setHours(base.getHours() + 2);
                    end.value = toInput(base);
                }
            }
            checkAvailability();
        });
        end.addEventListener("change", checkAvailability);
        asset.addEventListener("change", checkAvailability);

        form.addEventListener("submit", validateWindow);
        checkAvailability();
    }

    /* Character counters for textareas that declare data-counter */
    function initCounters() {
        document.querySelectorAll("textarea[data-counter]").forEach(function(area) {
            const target = document.getElementById(area.dataset.counter);
            if (!target) return;
            function update() {
                target.textContent = area.value.length + " / " + area.maxLength;
            }
            area.addEventListener("input", update);
            update();
        });
    }

    function initHomeGlow() {
        if (!window.matchMedia("(hover: hover)").matches) return;
        var previous = null;
        var x = 0, y = 0, frame = 0, inside = false;

        function paintHomeGlow() {
            frame = 0;
            var target = inside ? document.elementFromPoint(x, y) : null;
            var card = target && target.closest ? target.closest(".gv-shell .glass-panel") : null;
            if (card && card.classList.contains("gv-topbar")) card = null;
            var light = card ? card.querySelector(".gv-pointer-light") : null;
            if (previous && previous !== light) previous.classList.remove("is-lit");
            previous = light;
            if (!light) return;
            var box = card.getBoundingClientRect();
            var dx = x - box.left - card.clientLeft - 150;
            var dy = y - box.top - card.clientTop - 150;
            light.style.transform = "translate(" + dx + "px," + dy + "px)";
            light.classList.add("is-lit");
        }

        function schedule() {
            if (!frame) frame = window.requestAnimationFrame(paintHomeGlow);
        }
        function leave() {
            inside = false;
            schedule();
        }
        document.querySelectorAll(".gv-shell .glass-panel:not(.gv-topbar)").forEach(function(card) {
            var light = document.createElement("span");
            light.className = "gv-pointer-light";
            light.setAttribute("aria-hidden", "true");
            card.appendChild(light);
            card.addEventListener("transitionend", function(event) {
                if (event.target === card && event.propertyName === "transform") schedule();
            });
        });
        document.addEventListener("pointermove", function(event) {
            if (event.pointerType === "touch") return;
            inside = true;
            x = event.clientX;
            y = event.clientY;
            schedule();
        }, { passive: true });
        document.addEventListener("scroll", schedule, true);
        window.addEventListener("resize", schedule);
        window.addEventListener("blur", leave);
        document.documentElement.addEventListener("pointerleave", leave);
        document.addEventListener("pointercancel", leave);
    }

    function init() {
        initThemeToggle();
        var home = document.body.classList.contains("gv-admin-home");
        if (home) initHomeGlow();
        else initGlassHoverGlow();
        initRoleSwitch();
        initPasswordToggles();
        initPasswordStrength();
        initConfirmDialog();
        initReturnDialog();
        initQueues();
        initSearch();
        initSidebarToggle();
        initFlash();
        initCountUp();
        initRequestForm();
        initCounters();
        initPageLoading();
        if (!home) initAmbientCanvas();
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", init, { once: true });
    } else {
        init();
    }
}());

; (function() {
    'use strict';
    var root = document.documentElement;
    if (root.hasAttribute('data-gv-motion')) {
        return;
    }
    root.setAttribute('data-gv-motion', '');
    var replay = false;
    var active = null;

    document.addEventListener('click', function(event) {
        if (!event.target || typeof event.target.closest !== 'function') {
            return;
        }

        var button = event.target.closest('#gearvaultThemeToggle');
        if (!button || replay || event.defaultPrevented ||
            typeof document.startViewTransition !== 'function' ||
            window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
            return;
        }

        event.preventDefault();
        event.stopImmediatePropagation();
        if (active) {
            active.skipTransition();
        }
        root.classList.add('gv-fade');

        var called = false;
        function change() {
            if (called) {
                return;
            }
            called = true;
            replay = true;
            try {
                button.click();
            } finally {
                replay = false;
            }
        }

        try {
            var current = document.startViewTransition(change);
            active = current;
            var clear = function() {
                if (current !== active) {
                    return;
                }
                active = null;
                root.classList.remove('gv-fade');
            };
            current.finished.then(clear, clear);
        } catch (error) {
            active = null;
            root.classList.remove('gv-fade');
            change();
        }
    }, true);
}());