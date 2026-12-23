<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%-- Already signed in? Go straight to the right dashboard (unless a login attempt just failed). --%>
<c:if
	test="${not empty sessionScope.authUser and empty requestScope.loginFailed and empty requestScope.loginUnavailable and empty requestScope.errorMessage}">
	<c:redirect
		url="${sessionScope.role eq 'COORDINATOR' ? '/admin/dashboard' : '/organizer/dashboard'}" />
</c:if>
<c:set var="selRole"
	value="${requestScope.selectedRole eq 'ORGANIZER' ? 'ORGANIZER' : 'COORDINATOR'}" />
<!DOCTYPE html>
<html lang="en" data-theme="dark">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>GearVault OS | Portal Sign In</title>

<script>
	try {
		var savedTheme = localStorage.getItem("gearvault_theme");
		if (savedTheme === "light" || savedTheme === "dark") {
			document.documentElement.setAttribute("data-theme", savedTheme);
		}
	} catch (error) {
		// Use the default theme when browser storage is unavailable.
	}
</script>

<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link rel="stylesheet" media="print" onload="this.media='all'"
	href="https://fonts.googleapis.com/css2?family=Josefin+Sans:wght@400;500;600;700&display=swap">
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/assets/css/liquid-glass.css?v=9">
<script defer
	src="${pageContext.request.contextPath}/assets/js/liquid-motion.js?v=9"></script>
</head>

<body>
	<div class="ambient-scene" aria-hidden="true">
		<canvas id="mercuryCanvas"></canvas>
	</div>

	<div class="portal-shell frame-materialize" style="--frame-order: 0;">
		<div class="portal-topbar">
			<div class="brand-pill">
				<span class="dot"></span> <span><strong>GearVault OS</strong>
					&bull; Campus AV Portal</span>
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
			<p class="eyebrow-tag">University Equipment Tracker</p>
			<h1 class="welcome-heading">Sign in to Workspace</h1>

			<div class="role-switch" data-active="${selRole}" role="group"
				aria-label="Select portal role">
				<button type="button"
					class="role-btn ${selRole eq 'COORDINATOR' ? 'active' : ''}"
					data-role="COORDINATOR"
					aria-pressed="${selRole eq 'COORDINATOR'}">Coordinator</button>
				<button type="button"
					class="role-btn ${selRole eq 'ORGANIZER' ? 'active' : ''}"
					data-role="ORGANIZER" aria-pressed="${selRole eq 'ORGANIZER'}">Club
					Organizer</button>
			</div>

			<c:choose>
				<c:when test="${not empty requestScope.errorMessage}">
					<p class="badge-warn login-error" role="alert">
						<c:out value="${requestScope.errorMessage}" />
					</p>
				</c:when>
				<c:when test="${requestScope.loginUnavailable}">
					<p class="badge-warn login-error" role="alert">Sign-in is
						temporarily unavailable. Check that MySQL is running, then try
						again.</p>
				</c:when>
				<c:when test="${requestScope.loginFailed}">
					<p class="badge-warn login-error" role="alert">The username or
						password is incorrect for the selected role.</p>
				</c:when>
				<c:when test="${param.reason eq 'inactive'}">
					<p class="badge-warn login-error" role="alert">Your account is
						no longer active. Contact the coordinator.</p>
				</c:when>
				<c:when test="${param.reason eq 'signin'}">
					<p class="badge-warn login-error" role="alert">Please sign in to
						continue.</p>
				</c:when>
				<c:when test="${param.reason eq 'signedout'}">
					<p class="badge-ok login-error" role="status">You have been
						signed out.</p>
				</c:when>
			</c:choose>

			<form id="gearvaultLoginForm"
				action="${pageContext.request.contextPath}/LoginController"
				method="post" data-loading-message="Signing in to GearVault…">
				<input type="hidden" id="roleInput" name="role" value="${selRole}">

				<div class="glass-input-group">
					<label for="username" id="userIdentifierLabel" class="glass-label">
						Coordinator name or email </label> <input type="text" id="username"
						name="username" class="glass-input" placeholder="Campus Admin"
						autocomplete="username" maxlength="254"
						value="<c:out value='${requestScope.enteredName}'/>" required>
				</div>

				<div class="glass-input-group">
					<label for="password" class="glass-label">Access Passkey</label>
					<div class="password-wrap">
						<input type="password" id="password" name="password"
							class="glass-input" placeholder="••••••••"
							autocomplete="current-password" required>
						<button type="button" class="password-toggle"
							data-toggle-password="password" aria-pressed="false" hidden>Show</button>
					</div>
				</div>

				<p id="organizerAvailability" class="portal-note" hidden>Club
					Organizers sign in with the name or email and the temporary
					password given by the coordinator. You will be asked to choose a
					new password the first time.</p>

				<button type="submit" class="btn-yellow-primary"
					style="width: 100%; margin-top: 4px;">Access Command
					Dashboard &rarr;</button>
			</form>
		</main>
	</div>

	<div class="navigation-loader" aria-hidden="true">
		<div class="navigation-loader-card">
			<span data-loading-text>Signing in to GearVault…</span>
			<div class="login-loading-track">
				<span class="login-loading-bar"></span>
			</div>
		</div>
	</div>
	<div class="sr-only" role="status" data-loading-status></div>
</body>
</html>
