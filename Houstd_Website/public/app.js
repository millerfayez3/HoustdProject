const app = document.querySelector("#app");

const state = {
  role: localStorage.getItem("houstd-role") || "student",
  route: location.hash.replace("#", "") || "/splash",
  favoriteIds: new Set(["p2"]),
  selectedFilter: "All",
  userName: "Jonathan"
};

const navByRole = {
  student: [
    ["Home", "/student/home", "home"],
    ["Favorites", "/student/favorites", "heart"],
    ["Booking", "/student/booking", "booking"],
    ["Chat", "/chat", "chat"],
    ["Profile", "/profile", "profile"]
  ],
  owner: [
    ["Home", "/owner/home", "home"],
    ["Requests", "/owner/requests", "requests"],
    ["Add New", "/owner/add-property", "add"],
    ["Chat", "/chat", "chat"],
    ["Reviews", "/owner/reviews", "star"]
  ],
  admin: [
    ["Dashboard", "/admin/dashboard", "home"],
    ["Users", "/admin/users", "users"],
    ["Requests", "/admin/requests", "requests"],
    ["Scans", "/admin/scans", "check"],
    ["More", "/admin/more", "profile"]
  ]
};

const properties = [
  {
    id: "p1",
    name: "Wings Tower",
    type: "Apartment",
    location: "Minya",
    district: "University District",
    rating: 4.9,
    price: 2200,
    beds: 3,
    baths: 2,
    rooms: 2,
    gender: "Male",
    owner: "Mathew",
    status: "Visible"
  },
  {
    id: "p2",
    name: "Green House",
    type: "House",
    location: "Cairo",
    district: "Nasr City",
    rating: 4.8,
    price: 3100,
    beds: 4,
    baths: 2,
    rooms: 3,
    gender: "Female",
    owner: "Mona",
    status: "Visible"
  },
  {
    id: "p3",
    name: "Nile Studio",
    type: "Studio",
    location: "Giza",
    district: "Dokki",
    rating: 4.7,
    price: 1800,
    beds: 1,
    baths: 1,
    rooms: 1,
    gender: "Male",
    owner: "Karim",
    status: "Pending"
  },
  {
    id: "p4",
    name: "Sunset Residence",
    type: "Apartment",
    location: "Alexandria",
    district: "Smouha",
    rating: 4.6,
    price: 2700,
    beds: 2,
    baths: 1,
    rooms: 2,
    gender: "Female",
    owner: "Rana",
    status: "Visible"
  }
];

const requests = [
  { id: "r1", student: "Ahmed Hassan", property: "Wings Tower", date: "Today", status: "Pending", amount: "EGP 2,200" },
  { id: "r2", student: "Sara Adel", property: "Green House", date: "Yesterday", status: "Approved", amount: "EGP 3,100" },
  { id: "r3", student: "Mina Fady", property: "Nile Studio", date: "Jun 16", status: "Review", amount: "EGP 1,800" }
];

const notifications = [
  ["Booking request received", "Ahmed sent a rent request for Wings Tower.", "Today"],
  ["Payment proof uploaded", "Sara uploaded a payment receipt.", "Today"],
  ["Scan approved", "Student ID verification passed OCR review.", "Jun 18"]
];

const chatThreads = [
  { name: "Houstd Support", last: "Your booking contract is ready.", unread: 2 },
  { name: "Mathew Owner", last: "The room is available from July.", unread: 0 },
  { name: "Admin Team", last: "Please upload a clearer ID image.", unread: 1 }
];

const reviews = [
  ["Jonathan", "Clean place and close to campus.", 4.9],
  ["Sara", "Owner replies quickly and the apartment is quiet.", 4.8],
  ["Mina", "Good value for the monthly price.", 4.6]
];

window.addEventListener("hashchange", () => {
  state.route = location.hash.replace("#", "") || "/splash";
  render();
});

function go(route) {
  location.hash = route;
}

function setRole(role) {
  state.role = role;
  localStorage.setItem("houstd-role", role);
  go(role === "student" ? "/student/home" : role === "owner" ? "/owner/home" : "/admin/dashboard");
}

function icon(name) {
  const map = {
    home: "⌂",
    heart: "♡",
    booking: "▣",
    chat: "◌",
    profile: "●",
    requests: "!",
    add: "+",
    star: "★",
    users: "◉",
    check: "✓",
    bell: "!"
  };
  return map[name] || "•";
}

function money(value) {
  return `EGP ${Number(value).toLocaleString("en-US")}/mo`;
}

function isActive(route) {
  if (route === "/chat" && state.route === "/chat") return true;
  return state.route === route;
}

function layout(content, options = {}) {
  if (options.phone) {
    return `<section class="phone-screen">${content}</section>`;
  }

  const roleNav = navByRole[state.role];
  return `
    <section class="site-frame">
      <aside class="sidebar">
        <div class="brand">
          <div class="brand-mark">H</div>
          <div>
            <div class="brand-title">Houstd</div>
            <div class="brand-version">v.1.0</div>
          </div>
        </div>
        <div class="nav-group-label">Role</div>
        <div class="nav-list">
          ${["student", "owner", "admin"].map((role) => `
            <button class="nav-button ${state.role === role ? "active" : ""}" data-role="${role}">
              <span class="nav-dot"></span><span>${capitalize(role)}</span>
            </button>
          `).join("")}
        </div>
        <div class="nav-group-label">Navigation</div>
        <div class="nav-list">
          ${roleNav.map(([label, route, iconName]) => `
            <button class="nav-button ${isActive(route) ? "active" : ""}" data-go="${route}">
              <span>${icon(iconName)}</span><span>${label}</span>
            </button>
          `).join("")}
        </div>
      </aside>
      <section class="content">
        <div class="mobile-topbar">
          <div class="brand" style="padding:0">
            <div class="brand-mark" style="width:34px;height:34px;border-radius:10px;font-size:18px">H</div>
            <strong>Houstd</strong>
          </div>
          <button class="secondary-btn" data-go="/notifications">Alerts</button>
        </div>
        ${content}
        <nav class="bottom-nav">
          ${roleNav.map(([label, route, iconName]) => `
            <button class="${isActive(route) ? "active" : ""}" data-go="${route}">
              <span>${icon(iconName)}</span><span>${label}</span>
            </button>
          `).join("")}
        </nav>
      </section>
    </section>
  `;
}

function capitalize(value) {
  return value.charAt(0).toUpperCase() + value.slice(1);
}

function appHeader(title, subtitle, name = state.userName) {
  return `
    <header class="app-header">
      <div class="header-row">
        <div>
          <h1 class="header-title">${title}</h1>
          <p class="header-subtitle">${subtitle}</p>
        </div>
        <div style="display:flex;gap:10px;align-items:center">
          <button class="icon-btn" data-go="/notifications">${icon("bell")}</button>
          <button class="avatar" data-go="/profile">${name.charAt(0)}</button>
        </div>
      </div>
    </header>
  `;
}

function propertyCard(property, compact = false) {
  const isFav = state.favoriteIds.has(property.id);
  return `
    <article class="card property-card">
      <div class="property-media">
        <button class="heart-btn ${isFav ? "active" : ""}" data-favorite="${property.id}" title="Favorite">${isFav ? "♥" : "♡"}</button>
      </div>
      <div class="property-body">
        <h3 class="property-name">${property.name}</h3>
        <div class="meta-row">
          <span style="color:var(--yellow)">★</span><span>${property.rating}</span>
          <span style="color:var(--primary-green)">⌖</span><span>${property.location}</span>
        </div>
        <div class="price">${money(property.price)}</div>
        ${compact ? "" : `<button class="secondary-btn" style="width:100%;margin-top:10px" data-go="/property/${property.id}">View Details</button>`}
      </div>
    </article>
  `;
}

function requestItem(request) {
  const statusClass = request.status === "Pending" ? "warn" : request.status === "Review" ? "red" : "";
  return `
    <article class="list-item">
      <div class="thumb">${request.student.charAt(0)}</div>
      <div>
        <p class="list-title">${request.student}</p>
        <p class="list-subtitle">${request.property} · ${request.date} · ${request.amount}</p>
      </div>
      <span class="badge ${statusClass}">${request.status}</span>
    </article>
  `;
}

function renderSplash() {
  return layout(`
    <section class="splash">
      <div class="splash-card">
        <div class="brand-mark">H</div>
        <h1>Houstd</h1>
        <p>Made with love</p>
        <button class="primary-btn" data-go="/onboarding">let's start</button>
      </div>
    </section>
  `, { phone: true });
}

function renderOnboarding() {
  return layout(`
    <section class="auth-hero">
      <div class="brand-mark">H</div>
    </section>
    <section class="auth-panel">
      <h1 class="auth-title">Find best place<br>to stay in <span style="color:var(--primary-green)">good price</span></h1>
      <p class="muted">Search student homes, compare requests, handle approvals, and manage contracts from one Houstd web experience.</p>
      <div class="chip-row" style="margin:22px 0">
        <button class="chip active">Student</button>
        <button class="chip">Owner</button>
        <button class="chip">Admin</button>
      </div>
      <button class="primary-btn" style="width:100%" data-go="/sign-in">Next</button>
      <button class="ghost-btn" style="width:100%;margin-top:10px" data-go="/sign-in">skip</button>
    </section>
  `, { phone: true });
}

function renderSignIn() {
  return layout(`
    <section class="auth-hero"></section>
    <section class="auth-panel">
      <h1 class="auth-title">Let's Sign In</h1>
      <p class="muted">Choose the same role flow used in the Android application.</p>
      <div class="tabs" style="margin:18px 0">
        ${["student", "owner", "admin"].map((role) => `<button class="tab ${state.role === role ? "active" : ""}" data-tab-role="${role}">${capitalize(role)}</button>`).join("")}
      </div>
      <form class="form" data-auth-form>
        <div class="field">
          <label>Email</label>
          <div class="input-icon"><span class="icon">@</span><input class="input" type="email" placeholder="jonathan@email.com" /></div>
        </div>
        <div class="field">
          <label>Password</label>
          <div class="input-icon"><span class="icon">#</span><input class="input" type="password" placeholder="••••••••" /></div>
        </div>
        <button type="button" class="ghost-btn" style="justify-self:start;padding-left:0" data-go="/reset-password">Forgot password?</button>
        <button class="primary-btn" type="submit">Login</button>
        <div class="divider-text">OR</div>
        <button class="secondary-btn" type="button">Sign in with Hawya</button>
      </form>
      <div class="link-row" style="margin-top:22px">
        <span>Don't have an account?</span><button data-go="/register">Register</button>
      </div>
    </section>
  `, { phone: true });
}

function renderRegister() {
  return layout(`
    <section class="auth-hero"></section>
    <section class="auth-panel">
      <h1 class="auth-title">Create your account</h1>
      <form class="form" data-register-form>
        <div class="field"><label>Full name</label><input class="input" placeholder="Full name" /></div>
        <div class="field"><label>Email</label><input class="input" placeholder="jonathan@email.com" /></div>
        <div class="field"><label>Phone</label><input class="input" placeholder="+62 112-3288-9111" /></div>
        <div class="field"><label>Password</label><input class="input" type="password" placeholder="••••••••" /></div>
        <button class="primary-btn">Register</button>
      </form>
      <div class="link-row" style="margin-top:20px"><span>Already have an account?</span><button data-go="/sign-in">Login</button></div>
    </section>
  `, { phone: true });
}

function renderStudentHome() {
  const nearby = state.selectedFilter === "All" ? properties : properties.filter((p) => p.type === state.selectedFilter);
  return layout(`
    <main class="phone-screen">
      ${appHeader(`Hey, <strong>${state.userName}!</strong>`, "Let's start exploring")}
      <div class="floating-search">
        <div class="input-icon"><span class="icon">⌕</span><input class="input" placeholder="Search House, Apartment, etc" data-go="/student/search" /></div>
      </div>
      <section class="section">
        <div class="chip-row">
          <span style="align-self:center;color:var(--primary-green);font-size:12px;font-weight:800">AI Suggestions:</span>
          <button class="chip">Affordable room for male</button>
          <button class="chip">Female apartment in city</button>
          <button class="chip">Spacious with multiple rooms</button>
        </div>
      </section>
      <section class="section">
        <div class="section-head"><h2 class="section-title">Featured Estates</h2><button class="ghost-btn" data-go="/student/search">view all</button></div>
        <div class="h-scroll">${properties.slice(0, 3).map((p) => propertyCard(p)).join("")}</div>
      </section>
      <section class="section">
        <div class="section-head"><h2 class="section-title">Top Locations</h2><button class="ghost-btn" data-go="/student/search">explore</button></div>
        <div class="h-scroll">
          ${["Minya", "Cairo", "Giza", "Alexandria"].map((city) => `<article class="card location-card"><strong>${city}</strong><span>explore</span></article>`).join("")}
        </div>
      </section>
      <section class="section">
        <div class="section-head"><h2 class="section-title">Explore Nearby Estates</h2></div>
        <div class="chip-row" style="margin-bottom:14px">
          ${["All", "House", "Apartment", "Studio"].map((item) => `<button class="chip ${state.selectedFilter === item ? "active" : ""}" data-filter="${item}">${item}</button>`).join("")}
        </div>
        <div class="grid">${nearby.map((p) => propertyCard(p, true)).join("")}</div>
      </section>
    </main>
  `);
}

function renderSearch() {
  return layout(`
    <main class="screen">
      <div class="section-head">
        <div><h1 class="section-title">Search</h1><p class="muted">Search House, Apartment, etc</p></div>
        <button class="secondary-btn" data-go="/student/home">Back</button>
      </div>
      <div class="card panel">
        <div class="form-grid">
          <div class="field full"><label>Keyword</label><input class="input" placeholder="Search House, Apartment, etc" /></div>
          <div class="field"><label>Governorate</label><select class="select"><option>Minya</option><option>Cairo</option><option>Giza</option></select></div>
          <div class="field"><label>Property Type</label><select class="select"><option>All</option><option>House</option><option>Apartment</option></select></div>
          <div class="field"><label>Allowed Gender</label><select class="select"><option>Any</option><option>Male</option><option>Female</option></select></div>
          <div class="field"><label>Max Price</label><input class="input" value="3500" /></div>
        </div>
      </div>
      <section class="section" style="padding-left:0;padding-right:0">
        <div class="grid">${properties.map((p) => propertyCard(p)).join("")}</div>
      </section>
    </main>
  `);
}

function renderPropertyDetail(id) {
  const property = properties.find((item) => item.id === id) || properties[0];
  return layout(`
    <main class="screen">
      <button class="secondary-btn" data-go="/student/home">Back</button>
      <section class="detail-layout" style="margin-top:18px">
        <div>
          <div class="detail-hero"></div>
          <div class="card detail-panel" style="margin-top:16px">
            <h1 style="margin:0">${property.name}</h1>
            <p class="muted">${property.district}, ${property.location}</p>
            <div class="info-grid">
              <div class="info-tile"><strong>${property.rooms}</strong><br><span class="muted">Rooms</span></div>
              <div class="info-tile"><strong>${property.beds}</strong><br><span class="muted">Beds</span></div>
              <div class="info-tile"><strong>${property.baths}</strong><br><span class="muted">Baths</span></div>
            </div>
            <h3>Location & Public Facilities</h3>
            <p class="muted">Near university gates, public transportation, market, and pharmacy.</p>
            <h3>Reviews</h3>
            <div class="list">${reviews.map(([name, text, rating]) => `<div class="list-item"><div class="thumb">${name.charAt(0)}</div><div><p class="list-title">${name} · ${rating}</p><p class="list-subtitle">${text}</p></div><span class="badge">★</span></div>`).join("")}</div>
          </div>
        </div>
        <aside class="card detail-panel">
          <span class="badge">${property.type}</span>
          <h2>${money(property.price)}</h2>
          <p class="muted">Allowed gender: ${property.gender}</p>
          <button class="primary-btn" style="width:100%" data-go="/student/payment">Submit Rent Request</button>
          <button class="secondary-btn" style="width:100%;margin-top:10px" data-go="/chat">Chat with Owner</button>
          <button class="secondary-btn" style="width:100%;margin-top:10px" data-go="/student/agreement">View Agreement</button>
        </aside>
      </section>
    </main>
  `);
}

function renderFavorites() {
  const favorites = properties.filter((item) => state.favoriteIds.has(item.id));
  return layout(`
    <main class="screen">
      <h1 class="section-title">Favorite Estates</h1>
      <section class="section" style="padding-left:0;padding-right:0">
        ${favorites.length ? `<div class="grid">${favorites.map((p) => propertyCard(p)).join("")}</div>` : `
          <div class="card panel success-view">
            <div>
              <h2>Your favorite page is <span style="color:var(--primary-green)">empty</span></h2>
              <p class="muted">Click add button above to start exploring and choose your favorite estates.</p>
              <button class="primary-btn" data-go="/student/home">Continue Exploring</button>
            </div>
          </div>
        `}
      </section>
    </main>
  `);
}

function renderBooking() {
  return layout(`
    <main class="screen">
      <h1 class="section-title">My Booking</h1>
      <div class="list" style="margin-top:16px">
        ${requests.slice(0, 2).map(requestItem).join("")}
      </div>
      <div class="card panel" style="margin-top:18px">
        <h2>Transaction summary</h2>
        <p class="muted">Payment Detail</p>
        <div class="list">
          <div class="list-item"><div class="thumb">1</div><div><p class="list-title">Period time</p><p class="list-subtitle">1 month</p></div><strong>EGP 2,200</strong></div>
          <div class="list-item"><div class="thumb">2</div><div><p class="list-title">Monthly payment</p><p class="list-subtitle">Wings Tower</p></div><strong>EGP 2,200</strong></div>
        </div>
        <button class="primary-btn" style="width:100%;margin-top:16px" data-go="/student/payment">Pay rent</button>
      </div>
    </main>
  `);
}

function renderPayment() {
  return layout(`
    <main class="screen">
      <button class="secondary-btn" data-go="/student/booking">Back</button>
      <div class="card panel" style="margin-top:18px;max-width:680px">
        <h1 class="section-title">Payment Detail</h1>
        <div class="list" style="margin:18px 0">
          <div class="list-item"><div class="thumb">H</div><div><p class="list-title">Payment Method</p><p class="list-subtitle">Bank transfer or wallet proof upload</p></div><button class="secondary-btn">change</button></div>
          <div class="list-item"><div class="thumb">T</div><div><p class="list-title">Total</p><p class="list-subtitle">Includes first monthly rent</p></div><strong>EGP 2,200</strong></div>
        </div>
        <div class="upload-box">Upload payment proof</div>
        <button class="primary-btn" style="width:100%;margin-top:18px" data-go="/success/payment">Pay rent</button>
      </div>
    </main>
  `);
}

function renderOwnerHome() {
  return layout(`
    <main class="phone-screen">
      ${appHeader("Hey, <strong>Mathew!</strong>", "Manage your properties", "M")}
      <div class="floating-stats dashboard-grid" style="grid-template-columns:1fr 1fr">
        <article class="card stat-card"><div class="stat-value">1.2k</div><div class="stat-label">Total Views</div></article>
        <article class="card stat-card"><div class="stat-value">42</div><div class="stat-label">Bookings</div></article>
      </div>
      <section class="section">
        <article class="card panel">
          <h2 class="section-title">Performance Overview</h2>
          <p class="muted">Weekly activity breakdown</p>
          <div class="bar-chart">${[40, 60, 100, 70, 90, 50, 80].map((h) => `<div class="bar" style="height:${h}%"></div>`).join("")}</div>
        </article>
      </section>
      <section class="section">
        <div class="section-head"><h2 class="section-title">Your Apartments</h2><button class="ghost-btn">view all</button></div>
        <div class="h-scroll">${properties.slice(0, 3).map((p) => propertyCard(p)).join("")}</div>
      </section>
      <section class="section">
        <div class="section-head"><h2 class="section-title">Student Requests</h2><button class="ghost-btn" data-go="/owner/requests">view all</button></div>
        <div class="list">${requests.map(requestItem).join("")}</div>
      </section>
    </main>
  `);
}

function renderOwnerRequests() {
  return layout(`
    <main class="screen">
      <h1 class="section-title">Students Requests</h1>
      <div class="list" style="margin-top:16px">
        ${requests.map((request) => `
          <article class="list-item">
            <div class="thumb">${request.student.charAt(0)}</div>
            <div><p class="list-title">${request.student}</p><p class="list-subtitle">${request.property} · ${request.amount}</p></div>
            <button class="primary-btn" data-go="/owner/request-detail">Review</button>
          </article>
        `).join("")}
      </div>
    </main>
  `);
}

function renderRequestDetail() {
  return layout(`
    <main class="screen">
      <button class="secondary-btn" data-go="/owner/requests">Back</button>
      <article class="card panel" style="max-width:760px;margin-top:18px">
        <h1 class="section-title">Request Details</h1>
        <div class="list" style="margin:18px 0">
          <div class="list-item"><div class="thumb">A</div><div><p class="list-title">Requester</p><p class="list-subtitle">Ahmed Hassan · Student</p></div><span class="badge warn">Pending</span></div>
          <div class="list-item"><div class="thumb">W</div><div><p class="list-title">Property</p><p class="list-subtitle">Wings Tower · Minya</p></div><strong>EGP 2,200</strong></div>
        </div>
        <button class="primary-btn" data-go="/success/request">Accept & Confirm Booking</button>
        <button class="danger-btn" style="margin-left:10px">Reject</button>
      </article>
    </main>
  `);
}

function renderAddProperty() {
  return layout(`
    <main class="screen">
      <div class="section-head">
        <h1 class="section-title">Add New Property</h1>
        <button class="secondary-btn" data-go="/owner/home">Cancel</button>
      </div>
      <form class="card panel form" data-property-form>
        <div class="upload-box full">Tap to add photos<br><small>Tap an image to set as thumbnail</small></div>
        <div class="form-grid">
          <div class="field"><label>Property Name</label><input class="input" placeholder="e.g. Wings Tower" /></div>
          <div class="field"><label>Property Type</label><select class="select"><option>Apartment</option><option>House</option><option>Studio</option></select></div>
          <div class="field"><label>Allowed Gender</label><select class="select"><option>Male</option><option>Female</option></select></div>
          <div class="field"><label>Location</label><input class="input" placeholder="City, District" /></div>
          <div class="field"><label>Price / Month (EGP)</label><input class="input" placeholder="e.g. 290" /></div>
          <div class="field"><label>Minimum Stay (Months)</label><input class="input" value="1" /></div>
          <div class="field full"><label>Description</label><textarea class="textarea" placeholder="Describe your property..."></textarea></div>
          <div class="field full"><label>License Agreement Terms</label><textarea class="textarea" placeholder="Define the legal terms for this unit..."></textarea></div>
        </div>
        <button class="primary-btn">Publish Property</button>
      </form>
    </main>
  `);
}

function renderReviews() {
  return layout(`
    <main class="screen">
      <h1 class="section-title">Reviews</h1>
      <div class="list" style="margin-top:16px">
        ${reviews.map(([name, text, rating]) => `<article class="list-item"><div class="thumb">${name.charAt(0)}</div><div><p class="list-title">${name}</p><p class="list-subtitle">${text}</p></div><span class="badge">★ ${rating}</span></article>`).join("")}
      </div>
    </main>
  `);
}

function renderAdminDashboard() {
  return layout(`
    <main class="screen">
      ${appHeader("Hello, Admin", "Full System Control", "A")}
      <section class="dashboard-grid" style="margin-top:-34px;position:relative;z-index:2">
        <article class="card stat-card"><div class="stat-value">128</div><div class="stat-label">Total Users</div></article>
        <article class="card stat-card"><div class="stat-value">47</div><div class="stat-label">Properties</div></article>
        <article class="card stat-card" style="background:#fff8e1"><div class="stat-value">12</div><div class="stat-label">Pending</div></article>
        <article class="card stat-card" style="background:#e8f5e9"><div class="stat-value">35</div><div class="stat-label">Approved</div></article>
      </section>
      <section class="section" style="padding-left:0;padding-right:0">
        <h2 class="section-title">Recent Activity</h2>
        <div class="list" style="margin-top:14px">
          ${["New student registered", "Owner submitted Green House", "OCR scan approved", "Payment proof received"].map((item, index) => `<article class="list-item"><div class="thumb">${index + 1}</div><div><p class="list-title">${item}</p><p class="list-subtitle">System log · Today</p></div><span class="badge">Visible</span></article>`).join("")}
        </div>
      </section>
    </main>
  `);
}

function renderAdminUsers() {
  return layout(`
    <main class="screen">
      <h1 class="section-title">All Users</h1>
      <div class="list" style="margin-top:16px">
        ${["Jonathan Student", "Mathew Owner", "Sara Student", "Mona Owner"].map((name, index) => `<article class="list-item"><div class="thumb">${name.charAt(0)}</div><div><p class="list-title">${name}</p><p class="list-subtitle">${index % 2 ? "Owner" : "Student"} · verified</p></div><button class="secondary-btn" data-go="/admin/user-details">View</button></article>`).join("")}
      </div>
    </main>
  `);
}

function renderAdminRequests() {
  return layout(`
    <main class="screen">
      <h1 class="section-title">Requests</h1>
      <div class="list" style="margin-top:16px">${requests.map(requestItem).join("")}</div>
    </main>
  `);
}

function renderAdminScans() {
  return layout(`
    <main class="screen">
      <h1 class="section-title">Pending Scans</h1>
      <div class="list" style="margin-top:16px">
        ${["National ID front", "National ID back", "Contract signature"].map((name, index) => `<article class="list-item"><div class="thumb">${index + 1}</div><div><p class="list-title">${name}</p><p class="list-subtitle">OCR confidence ${92 - index * 4}%</p></div><div><button class="primary-btn">Approve</button> <button class="danger-btn">Reject</button></div></article>`).join("")}
      </div>
    </main>
  `);
}

function renderAdminMore() {
  return layout(`
    <main class="screen">
      <article class="card panel" style="max-width:720px">
        <span class="badge">Admin</span>
        <h1>Full System Control</h1>
        <div class="list">
          <button class="list-item" data-go="/admin/users"><div class="thumb">U</div><div><p class="list-title">Users</p><p class="list-subtitle">Manage accounts and verification status</p></div><span>›</span></button>
          <button class="list-item" data-go="/chat"><div class="thumb">C</div><div><p class="list-title">Chat Inbox</p><p class="list-subtitle">Reply to support messages</p></div><span>›</span></button>
          <button class="list-item" data-go="/sign-in"><div class="thumb">L</div><div><p class="list-title">Logout</p><p class="list-subtitle">Return to sign in</p></div><span>›</span></button>
        </div>
      </article>
    </main>
  `);
}

function renderNotifications() {
  return layout(`
    <main class="screen">
      <div class="section-head"><h1 class="section-title">Notifications</h1><button class="secondary-btn" data-go="${state.role === "student" ? "/student/home" : state.role === "owner" ? "/owner/home" : "/admin/dashboard"}">Back</button></div>
      <h3>Today</h3>
      <div class="list">${notifications.map(([title, body, date]) => `<article class="list-item"><div class="thumb">!</div><div><p class="list-title">${title}</p><p class="list-subtitle">${body}</p></div><span class="badge">${date}</span></article>`).join("")}</div>
    </main>
  `);
}

function renderProfile() {
  return layout(`
    <main class="screen">
      <article class="card panel" style="max-width:760px">
        <div style="display:flex;align-items:center;gap:16px">
          <div class="avatar" style="width:72px;height:72px;font-size:28px">${state.role.charAt(0).toUpperCase()}</div>
          <div>
            <h1 style="margin:0">Profile</h1>
            <p class="muted">${capitalize(state.role)} account</p>
          </div>
        </div>
        <div class="dashboard-grid" style="grid-template-columns:repeat(3,1fr);margin:22px 0">
          <article class="stat-card card"><div class="stat-value">12</div><div class="stat-label">Listings</div></article>
          <article class="stat-card card"><div class="stat-value">7</div><div class="stat-label">Sold</div></article>
          <article class="stat-card card"><div class="stat-value">19</div><div class="stat-label">Reviews</div></article>
        </div>
        <button class="primary-btn" data-go="/edit-profile">Edit Profile</button>
        <button class="secondary-btn" data-go="/change-password" style="margin-left:10px">Change Password</button>
      </article>
    </main>
  `);
}

function renderChat() {
  return layout(`
    <main class="screen">
      <h1 class="section-title">Chat</h1>
      <section class="chat-layout" style="margin-top:16px">
        <div class="list">
          ${chatThreads.map((thread) => `<button class="list-item chat-thread"><div class="thumb">${thread.name.charAt(0)}</div><div><p class="list-title">${thread.name}</p><p class="list-subtitle">${thread.last}</p></div>${thread.unread ? `<span class="badge">${thread.unread}</span>` : ""}</button>`).join("")}
        </div>
        <article class="card chat-box">
          <div class="chat-head"><strong>Houstd Support</strong><p class="muted" style="margin:4px 0 0">Online</p></div>
          <div class="messages">
            <div class="message">Hello, how can we help with your booking?</div>
            <div class="message sent">I want to confirm my contract and payment proof.</div>
            <div class="message">Your booking contract is ready.</div>
          </div>
          <div class="chat-compose"><div class="input-icon"><span class="icon">+</span><input class="input" placeholder="Message" /></div></div>
        </article>
      </section>
    </main>
  `);
}

function renderSimpleForm(title, fields, submitText = "Update Profile") {
  return layout(`
    <main class="screen">
      <button class="secondary-btn" data-go="/profile">Back</button>
      <form class="card panel form" style="max-width:680px;margin-top:18px" data-simple-form>
        <h1 class="section-title">${title}</h1>
        ${fields.map((field) => `<div class="field"><label>${field}</label><input class="input" placeholder="${field}" /></div>`).join("")}
        <button class="primary-btn">${submitText}</button>
      </form>
    </main>
  `);
}

function renderAgreement() {
  return layout(`
    <main class="screen">
      <button class="secondary-btn" data-go="/student/booking">Back</button>
      <article class="card panel" style="max-width:820px;margin-top:18px">
        <h1 class="section-title">Agreement</h1>
        <p class="muted">This contract view mirrors the Android agreement flow for rent requests, ID upload, signature, and payment proof.</p>
        <div class="list">
          <div class="list-item"><div class="thumb">1</div><div><p class="list-title">ID Upload</p><p class="list-subtitle">Upload national ID front and back.</p></div><button class="secondary-btn">Upload</button></div>
          <div class="list-item"><div class="thumb">2</div><div><p class="list-title">Signature</p><p class="list-subtitle">Draw or type your signature.</p></div><button class="secondary-btn">Sign</button></div>
          <div class="list-item"><div class="thumb">3</div><div><p class="list-title">Contract View</p><p class="list-subtitle">Review legal terms before payment.</p></div><button class="primary-btn" data-go="/student/payment">Continue</button></div>
        </div>
      </article>
    </main>
  `);
}

function renderSuccess(kind) {
  const text = kind === "payment" ? "Your transaction is success" : kind === "request" ? "Request Submitted successfully" : "New Property submitted successfully";
  const home = state.role === "owner" ? "/owner/home" : "/student/home";
  return layout(`
    <main class="screen success-view">
      <div>
        <div class="success-mark">✓</div>
        <h1>${text}</h1>
        <p class="muted">Lorem ipsum dolor sit amet, consectetur.</p>
        <button class="primary-btn" data-go="${home}">Back to Home</button>
      </div>
    </main>
  `);
}

function render() {
  const route = state.route;
  if (route === "/splash") app.innerHTML = renderSplash();
  else if (route === "/onboarding") app.innerHTML = renderOnboarding();
  else if (route === "/sign-in") app.innerHTML = renderSignIn();
  else if (route === "/register") app.innerHTML = renderRegister();
  else if (route === "/reset-password") app.innerHTML = renderSimpleForm("Reset Password", ["Email"], "Submit OTP");
  else if (route === "/student/home") app.innerHTML = renderStudentHome();
  else if (route === "/student/search") app.innerHTML = renderSearch();
  else if (route.startsWith("/property/")) app.innerHTML = renderPropertyDetail(route.split("/").pop());
  else if (route === "/student/favorites") app.innerHTML = renderFavorites();
  else if (route === "/student/booking") app.innerHTML = renderBooking();
  else if (route === "/student/payment") app.innerHTML = renderPayment();
  else if (route === "/student/agreement") app.innerHTML = renderAgreement();
  else if (route === "/owner/home") app.innerHTML = renderOwnerHome();
  else if (route === "/owner/requests") app.innerHTML = renderOwnerRequests();
  else if (route === "/owner/request-detail") app.innerHTML = renderRequestDetail();
  else if (route === "/owner/add-property") app.innerHTML = renderAddProperty();
  else if (route === "/owner/reviews") app.innerHTML = renderReviews();
  else if (route === "/admin/dashboard") app.innerHTML = renderAdminDashboard();
  else if (route === "/admin/users") app.innerHTML = renderAdminUsers();
  else if (route === "/admin/user-details") app.innerHTML = renderSimpleForm("Admin User Details", ["Full name", "Email", "Phone", "Role"], "Update User");
  else if (route === "/admin/requests") app.innerHTML = renderAdminRequests();
  else if (route === "/admin/scans") app.innerHTML = renderAdminScans();
  else if (route === "/admin/more") app.innerHTML = renderAdminMore();
  else if (route === "/notifications") app.innerHTML = renderNotifications();
  else if (route === "/profile") app.innerHTML = renderProfile();
  else if (route === "/edit-profile") app.innerHTML = renderSimpleForm("Edit Profile", ["Full name", "Email", "Phone"], "Update Profile");
  else if (route === "/change-password") app.innerHTML = renderSimpleForm("Change Password", ["Current Password", "New Password", "Confirm New password"], "Update Password");
  else if (route === "/chat") app.innerHTML = renderChat();
  else if (route.startsWith("/success/")) app.innerHTML = renderSuccess(route.split("/").pop());
  else {
    state.route = "/splash";
    location.hash = "/splash";
    return;
  }
  bindEvents();
}

function bindEvents() {
  document.querySelectorAll("[data-go]").forEach((element) => {
    element.addEventListener("click", () => go(element.dataset.go));
  });

  document.querySelectorAll("[data-role]").forEach((element) => {
    element.addEventListener("click", () => setRole(element.dataset.role));
  });

  document.querySelectorAll("[data-tab-role]").forEach((element) => {
    element.addEventListener("click", () => {
      state.role = element.dataset.tabRole;
      localStorage.setItem("houstd-role", state.role);
      render();
    });
  });

  document.querySelectorAll("[data-filter]").forEach((element) => {
    element.addEventListener("click", () => {
      state.selectedFilter = element.dataset.filter;
      render();
    });
  });

  document.querySelectorAll("[data-favorite]").forEach((element) => {
    element.addEventListener("click", (event) => {
      event.stopPropagation();
      const id = element.dataset.favorite;
      if (state.favoriteIds.has(id)) state.favoriteIds.delete(id);
      else state.favoriteIds.add(id);
      render();
    });
  });

  const authForm = document.querySelector("[data-auth-form]");
  if (authForm) {
    authForm.addEventListener("submit", (event) => {
      event.preventDefault();
      setRole(state.role);
    });
  }

  document.querySelectorAll("form").forEach((form) => {
    if (form.dataset.authForm !== undefined) return;
    form.addEventListener("submit", (event) => {
      event.preventDefault();
      go(form.dataset.propertyForm !== undefined ? "/success/property" : "/success/request");
    });
  });
}

if (!location.hash) {
  location.hash = "/splash";
} else {
  render();
}
