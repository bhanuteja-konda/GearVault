<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8" isErrorPage="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html lang="en" data-theme="dark">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>GearVault OS | Something went wrong</title>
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

		<main class="portal-card glass-panel" style="text-align: center;">
			<div class="error-code">
				<c:out value="${empty code ? 500 : code}" />
			</div>
			<c:choose>
				<c:when test="${code == 403}">
					<h1 class="welcome-heading">Access denied</h1>
					<p class="page-note">Your account is not allowed to open this
						page, or the form you sent has expired. Go back and try again.</p>
				</c:when>
				<c:when test="${code == 404}">
					<h1 class="welcome-heading">Page not found</h1>
					<p class="page-note">The page you asked for does not exist.</p>
				</c:when>
				<c:when test="${code == 400}">
					<h1 class="welcome-heading">Bad request</h1>
					<p class="page-note">That request could not be understood.</p>
				</c:when>
				<c:when test="${code == 503}">
					<h1 class="welcome-heading">Database unavailable</h1>
					<p class="page-note">GearVault cannot reach MySQL right now.
						Check that the database is running and try again.</p>
				</c:when>
				<c:otherwise>
					<h1 class="welcome-heading">Something went wrong</h1>
					<p class="page-note">The server hit an unexpected problem. If
						it keeps happening, check that MySQL is running and the schema
						is installed.</p>
				</c:otherwise>
			</c:choose>
			<div class="portal-links">
				<a class="link-inline" href="${ctx}/index.jsp">Back to sign in</a>
			</div>
		</main>
	</div>
</body>
</html>
