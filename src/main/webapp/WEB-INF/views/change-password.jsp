<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="forced" value="${sessionScope.authUser.mustChangePassword}" />
<c:set var="homeUrl"
	value="${sessionScope.role eq 'COORDINATOR' ? '/admin/dashboard' : '/organizer/dashboard'}" />
<!DOCTYPE html>
<html lang="en" data-theme="dark">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Change Password | GearVault OS</title>
<script>
	try {
		var savedTheme = localStorage.getItem("gearvault_theme");
		if (savedTheme === "light" || savedTheme === "dark") {
			document.documentElement.setAttribute("data-theme", savedTheme);
		}
	} catch (e) {
	}
</script>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link rel="stylesheet" media="print" onload="this.media='all'"
	href="https://fonts.googleapis.com/css2?family=Josefin+Sans:wght@400;500;600;700&display=swap">
<link rel="stylesheet" href="${ctx}/assets/css/liquid-glass.css?v=9">
<script defer src="${ctx}/assets/js/liquid-motion.js?v=9"></script>
</head>
<body>
	<div class="ambient-scene" aria-hidden="true">
		<canvas id="mercuryCanvas"></canvas>
	</div>

	<div class="portal-shell frame-materialize" style="--frame-order: 0;">
		<div class="portal-topbar">
			<div class="brand-pill">
				<span class="dot"></span> <span><strong>GearVault OS</strong>
					&bull; <c:out value="${sessionScope.fullName}" /></span>
			</div>
			<button type="button" id="gearvaultThemeToggle"
				class="nav-theme-pill" aria-label="Switch theme"
				title="Switch theme">
				<span class="nav-theme-thumb" aria-hidden="true"></span> <span
					class="nav-theme-glyph sun" aria-hidden="true">&#9728;&#65039;</span>
				<span class="nav-theme-glyph moon" aria-hidden="true">&#127769;</span>
			</button>
		</div>

		<main class="portal-card glass-panel">
			<p class="eyebrow-tag">
				<c:choose>
					<c:when test="${forced}">First sign-in</c:when>
					<c:otherwise>Account security</c:otherwise>
				</c:choose>
			</p>
			<h1 class="welcome-heading">Choose a new password</h1>
			<c:if test="${forced}">
				<p class="portal-note">You signed in with a temporary password.
					Set your own password to open your workspace.</p>
			</c:if>

			<c:if test="${not empty requestScope.formError}">
				<p class="form-error" role="alert">
					<c:out value="${requestScope.formError}" />
				</p>
			</c:if>

			<form method="post" action="${ctx}/change-password"
				data-password-form data-loading-message="Updating your password…">
				<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">

				<div class="glass-input-group">
					<label class="glass-label" for="currentPassword">Current
						password</label>
					<div class="password-wrap">
						<input class="glass-input" type="password" id="currentPassword"
							name="currentPassword" autocomplete="current-password" required>
						<button type="button" class="password-toggle"
							data-toggle-password="currentPassword" hidden>Show</button>
					</div>
				</div>

				<div class="glass-input-group">
					<label class="glass-label" for="newPassword">New password</label>
					<div class="password-wrap">
						<input class="glass-input" type="password" id="newPassword"
							name="newPassword" autocomplete="new-password" minlength="12"
							maxlength="72" required>
						<button type="button" class="password-toggle"
							data-toggle-password="newPassword" hidden>Show</button>
					</div>
					<div class="strength-meter" data-strength data-level="0">
						<span></span><span></span><span></span><span></span>
					</div>
					<span class="field-hint" data-strength-label>At least 12
						characters</span>
				</div>

				<div class="glass-input-group">
					<label class="glass-label" for="confirmPassword">Confirm
						new password</label> <input class="glass-input" type="password"
						id="confirmPassword" name="confirmPassword"
						autocomplete="new-password" minlength="12" maxlength="72" required>
				</div>

				<button type="submit" class="btn-yellow-primary"
					style="width: 100%; margin-top: 4px;">Save new password
					&rarr;</button>
			</form>

			<div class="portal-links">
				<c:choose>
					<c:when test="${forced}">
						<form method="post" action="${ctx}/logout" class="inline-form">
							<button type="submit" class="password-toggle"
								style="position: static; transform: none;">Sign out</button>
						</form>
					</c:when>
					<c:otherwise>
						<a class="link-inline" href="${ctx}${homeUrl}"
							data-loading-message="Back to your dashboard…">Back to
							dashboard</a>
					</c:otherwise>
				</c:choose>
			</div>
		</main>
	</div>

	<div class="navigation-loader" aria-hidden="true">
		<div class="navigation-loader-card">
			<span data-loading-text></span>
			<div class="login-loading-track">
				<span class="login-loading-bar"></span>
			</div>
		</div>
	</div>
	<div class="sr-only" role="status" data-loading-status></div>
</body>
</html>
