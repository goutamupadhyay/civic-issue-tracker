const baseUrl = "http://localhost:8080/api";
let currentUser = null;
let userLocation = { lat: null, lon: null };

// Helper for fetching with retries (used by notifications and other components)
async function fetchWithRetry(url, options = {}, retries = 3, delay = 1000) {
    for (let i = 0; i < retries; i++) {
        try {
            const response = await fetch(url, options);
            // If 403, don't retry as it's a permission issue, not network
            if (response.status === 403) return response;
            if (response.ok) return response;
            // For 5xx errors, we might want to retry
            if (response.status < 500 && response.status !== 429) return response;
        } catch (error) {
            if (i === retries - 1) throw error;
        }
        await new Promise(resolve => setTimeout(resolve, delay));
    }
    throw new Error(`Failed to fetch ${url} after ${retries} retries`);
}

// ============================================
// USER MANAGEMENT
// ============================================

async function register() {
  const roleElement = document.getElementById("role");
  const requestedRole = roleElement ? roleElement.value : "USER";
  
  const user = {
    name: document.getElementById("name").value,
    email: document.getElementById("email").value,
    password: document.getElementById("password").value,
    address: document.getElementById("address").value,
    phone: document.getElementById("phone").value,
    requestedRole: requestedRole
  };

  try {
    const response = await fetch(`${baseUrl}/users/register`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(user)
    });

    if (response.ok) {
      if (requestedRole === "MUNICIPAL") {
        alert("✅ Municipal account registered! Your account is pending admin approval. You will be able to login once approved.");
      } else {
        alert("✅ Registered successfully! Please login now.");
      }
      window.location.href = "/login.html";
    } else {
      const text = await response.text();
      alert("❌ Registration failed! " + text);
    }
  } catch (error) {
    alert("⚠️ Server Error: " + error);
  }
}

async function loginUser() {
  const email = document.getElementById("email").value;
  const password = document.getElementById("password").value;

  // Note: This uses form-based login, handled by Spring Security
  // The form should submit to /api/users/login
}

async function getCurrentUser() {
  try {
    const response = await fetch(`${baseUrl}/users/me`, {
      credentials: 'include'
    });
    if (response.ok) {
      currentUser = await response.json();
      return currentUser;
    }
    return null;
  } catch (error) {
    console.error("Error getting current user:", error);
    return null;
  }
}

async function updateLocation(lat, lon) {
  try {
    const email = currentUser?.email || localStorage.getItem("email");
    if (!email) {
      console.error("No email found for location update");
      return false;
    }
    
    const response = await fetch(`${baseUrl}/users/location`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "X-User-Email": email
      },
      credentials: 'include',
      body: JSON.stringify({ latitude: lat, longitude: lon })
    });
    
    if (response.ok) {
      const result = await response.text();
      console.log("Location updated successfully:", result);
      userLocation = { lat, lon };
      localStorage.setItem("userLocation", JSON.stringify(userLocation));
      return true;
    } else {
      const errorText = await response.text();
      console.error("Failed to update location:", errorText);
      return false;
    }
  } catch (error) {
    console.error("Error updating location:", error);
    return false;
  }
}

// ============================================
// ISSUE MANAGEMENT
// ============================================

async function reportIssue(formData) {
  try {
    const response = await fetch(`${baseUrl}/issues`, {
      method: "POST",
      credentials: 'include',
      body: formData
    });

    if (response.ok) {
      const issue = await response.json();
      alert("✅ Issue reported successfully!");
      window.location.href = `/issue-details.html?id=${issue.id}`;
      return issue;
    } else {
      const error = await response.text();
      alert("❌ Failed to report issue: " + error);
      return null;
    }
  } catch (error) {
    alert("⚠️ Server Error: " + error);
    return null;
  }
}

async function getIssueById(id) {
  try {
    const url = userLocation.lat && userLocation.lon
      ? `${baseUrl}/issues/${id}?lat=${userLocation.lat}&lon=${userLocation.lon}`
      : `${baseUrl}/issues/${id}`;
    
    const response = await fetch(url, {
      credentials: 'include'
    });
    
    if (response.ok) {
      return await response.json();
    }
    return null;
  } catch (error) {
    console.error("Error fetching issue:", error);
    return null;
  }
}

async function getNearbyIssues(lat, lon, radius = 20, status = null, category = null) {
  try {
    if (!lat || !lon) {
      console.error("Latitude and longitude are required");
      return [];
    }
    
    let url = `${baseUrl}/issues/nearby?lat=${lat}&lon=${lon}&radius=${radius}`;
    if (status) url += `&status=${status}`;
    if (category) url += `&category=${category}`;
    
    console.log("Fetching nearby issues from:", url);
    
    const response = await fetch(url, {
      credentials: 'include'
    });
    
    if (response.ok) {
      const issues = await response.json();
      console.log("Received issues:", issues);
      return issues || [];
    } else {
      console.error("Failed to fetch issues. Status:", response.status);
      const errorText = await response.text();
      console.error("Error response:", errorText);
      return [];
    }
  } catch (error) {
    console.error("Error fetching nearby issues:", error);
    return [];
  }
}

async function getAllIssues(status = null, category = null) {
  try {
    let url = `${baseUrl}/issues`;
    if (status) url += `?status=${status}`;
    if (category) url += (status ? '&' : '?') + `category=${category}`;
    
    const response = await fetch(url, {
      credentials: 'include'
    });
    
    if (response.ok) {
      return await response.json();
    }
    return [];
  } catch (error) {
    console.error("Error fetching issues:", error);
    return [];
  }
}

async function getMyIssues() {
  try {
    const response = await fetch(`${baseUrl}/issues/my-issues`, {
      credentials: 'include'
    });
    
    if (response.ok) {
      return await response.json();
    }
    return [];
  } catch (error) {
    console.error("Error fetching my issues:", error);
    return [];
  }
}

async function deleteIssue(id) {
  try {
    const response = await fetch(`${baseUrl}/issues/${id}`, {
      method: "DELETE",
      credentials: 'include'
    });
    
    if (response.ok) {
      alert("✅ Issue deleted successfully!");
      return true;
    } else {
      alert("❌ Failed to delete issue");
      return false;
    }
  } catch (error) {
    alert("⚠️ Server Error: " + error);
    return false;
  }
}

// ============================================
// COMMENTS
// ============================================

async function addComment(issueId, content) {
  try {
    const response = await fetch(`${baseUrl}/comments`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      credentials: 'include',
      body: JSON.stringify({ issueId, content })
    });

    if (response.ok) {
      const comment = await response.json();
      return comment;
    }
    return null;
  } catch (error) {
    console.error("Error adding comment:", error);
    return null;
  }
}

async function getCommentsByIssue(issueId) {
  try {
    const response = await fetch(`${baseUrl}/comments/issue/${issueId}`, {
      credentials: 'include'
    });
    
    if (response.ok) {
      return await response.json();
    }
    return [];
  } catch (error) {
    console.error("Error fetching comments:", error);
    return [];
  }
}

async function deleteComment(commentId) {
  try {
    const response = await fetch(`${baseUrl}/comments/${commentId}`, {
      method: "DELETE",
      credentials: 'include'
    });
    
    return response.ok;
  } catch (error) {
    console.error("Error deleting comment:", error);
    return false;
  }
}

// ============================================
// VOTING
// ============================================

async function voteOnIssue(issueId, voteType) {
  try {
    const response = await fetch(`${baseUrl}/votes`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      credentials: 'include',
      body: JSON.stringify({ issueId, voteType })
    });

    if (response.ok || response.status === 204) {
      // Get updated statistics
      return await getVoteStatistics(issueId);
    }
    return null;
  } catch (error) {
    console.error("Error voting:", error);
    return null;
  }
}

async function getVoteStatistics(issueId) {
  try {
    const response = await fetch(`${baseUrl}/votes/issue/${issueId}`, {
      credentials: 'include'
    });
    
    if (response.ok) {
      return await response.json();
    }
    return null;
  } catch (error) {
    console.error("Error fetching vote statistics:", error);
    return null;
  }
}

async function getUserVote(issueId) {
  try {
    const response = await fetch(`${baseUrl}/votes/issue/${issueId}/user`, {
      credentials: 'include'
    });
    
    if (response.ok) {
      const voteType = await response.text();
      return voteType === "UP" ? "UP" : voteType === "DOWN" ? "DOWN" : null;
    }
    return null;
  } catch (error) {
    console.error("Error fetching user vote:", error);
    return null;
  }
}

async function removeVote(issueId) {
  try {
    const response = await fetch(`${baseUrl}/votes/issue/${issueId}`, {
      method: "DELETE",
      credentials: 'include'
    });
    
    return response.ok;
  } catch (error) {
    console.error("Error removing vote:", error);
    return false;
  }
}

// ============================================
// NOTIFICATIONS
// ============================================

async function getNotifications(unreadOnly = false) {
  try {
    const url = unreadOnly 
      ? `${baseUrl}/notifications?unreadOnly=true`
      : `${baseUrl}/notifications`;
    
    const response = await fetch(url, {
      credentials: 'include'
    });
    
    if (response.ok) {
      return await response.json();
    }
    return [];
  } catch (error) {
    console.error("Error fetching notifications:", error);
    return [];
  }
}

async function getUnreadCount() {
  try {
    const response = await fetch(`${baseUrl}/notifications/unread/count`, {
      credentials: 'include'
    });
    
    if (response.ok) {
      return await response.json();
    }
    return 0;
  } catch (error) {
    console.error("Error fetching unread count:", error);
    return 0;
  }
}

async function markNotificationAsRead(notificationId) {
  try {
    const response = await fetch(`${baseUrl}/notifications/${notificationId}/read`, {
      method: "PUT",
      credentials: 'include'
    });
    
    return response.ok;
  } catch (error) {
    console.error("Error marking notification as read:", error);
    return false;
  }
}

async function markAllNotificationsAsRead() {
  try {
    const response = await fetch(`${baseUrl}/notifications/read-all`, {
      method: "PUT",
      credentials: 'include'
    });
    
    return response.ok;
  } catch (error) {
    console.error("Error marking all as read:", error);
    return false;
  }
}

// ============================================
// ADMIN FUNCTIONS
// ============================================

async function updateIssueStatus(issueId, status, assignedTo = null) {
  try {
    let url = `${baseUrl}/admin/issues/${issueId}/status?status=${status}`;
    if (assignedTo) url += `&assignedTo=${assignedTo}`;
    
    const response = await fetch(url, {
      method: "PUT",
      credentials: 'include'
    });
    
    if (response.ok) {
      return await response.json();
    }
    return null;
  } catch (error) {
    console.error("Error updating issue status:", error);
    return null;
  }
}

async function assignIssue(issueId, assignedToEmail) {
  try {
    const response = await fetch(`${baseUrl}/admin/issues/${issueId}/assign?assignedTo=${assignedToEmail}`, {
      method: "PUT",
      credentials: 'include'
    });
    
    if (response.ok) {
      return await response.json();
    }
    return null;
  } catch (error) {
    console.error("Error assigning issue:", error);
    return null;
  }
}

async function getAdminStatistics() {
  try {
    const response = await fetch(`${baseUrl}/admin/statistics`, {
      credentials: 'include'
    });
    
    if (response.ok) {
      return await response.json();
    }
    return null;
  } catch (error) {
    console.error("Error fetching statistics:", error);
    return null;
  }
}

// ============================================
// NOTIFICATION SYSTEM
// ============================================

let notificationPollInterval = null;
let unreadNotificationCount = 0;

// Get all notifications for current user
async function getNotifications(unreadOnly = false) {
  try {
    const url = unreadOnly ? `${baseUrl}/notifications?unreadOnly=true` : `${baseUrl}/notifications`;
    const response = await fetchWithRetry(url, {
      credentials: 'include'
    });
    if (response.ok) {
      return await response.json();
    }
    return [];
  } catch (error) {
    console.error('Error fetching notifications:', error);
    return [];
  }
}

// Get unread notification count
async function getUnreadNotificationCount() {
  try {
    const response = await fetchWithRetry(`${baseUrl}/notifications/unread/count`, {
      credentials: 'include'
    });
    if (response.ok) {
      return await response.json();
    }
    return 0;
  } catch (error) {
    console.error('Error fetching unread count:', error);
    return 0;
  }
}

// Mark notification as read
async function markNotificationAsRead(notificationId) {
  try {
    const response = await fetchWithRetry(`${baseUrl}/notifications/${notificationId}/read`, {
      method: 'PUT',
      credentials: 'include'
    });
    return response.ok;
  } catch (error) {
    console.error('Error marking notification as read:', error);
    return false;
  }
}

// Mark all notifications as read
async function markAllNotificationsAsRead() {
  try {
    const response = await fetchWithRetry(`${baseUrl}/notifications/read-all`, {
      method: 'PUT',
      credentials: 'include'
    });
    if (response.ok) {
      await updateNotificationUI();
      return true;
    }
    return false;
  } catch (error) {
    console.error('Error marking all notifications as read:', error);
    return false;
  }
}

// Delete notification
async function deleteNotification(notificationId) {
  try {
    const response = await fetchWithRetry(`${baseUrl}/notifications/${notificationId}`, {
      method: 'DELETE',
      credentials: 'include'
    });
    if (response.ok) {
      await updateNotificationUI();
      return true;
    }
    return false;
  } catch (error) {
    console.error('Error deleting notification:', error);
    return false;
  }
}

// Toggle notification dropdown
function toggleNotificationDropdown() {
  const dropdown = document.getElementById('notificationDropdown');
  if (dropdown) {
    const isShowing = dropdown.classList.contains('show');
    if (isShowing) {
      dropdown.classList.remove('show');
    } else {
      dropdown.classList.add('show');
      loadNotifications();
    }
  }
}

// Load and display notifications
async function loadNotifications() {
  const container = document.getElementById('notificationList');
  if (!container) return;

  container.innerHTML = '<div style="padding: 2rem; text-align: center; color: var(--text-muted);">Loading...</div>';

  const notifications = await getNotifications();
  
  if (!notifications || notifications.length === 0) {
    container.innerHTML = `
      <div class="notification-empty">
        <div class="notification-empty-icon">🔔</div>
        <p>No notifications yet</p>
      </div>
    `;
    return;
  }

  container.innerHTML = notifications.map(notif => `
    <div class="notification-item ${notif.isRead ? '' : 'unread'}" 
         onclick="handleNotificationClick(${notif.id}, ${notif.issueId || null})">
      <div style="display: flex; align-items: start; gap: 0.75rem;">
        <span class="notification-type-icon notification-type-${notif.type}">
          ${getNotificationIcon(notif.type)}
        </span>
        <div class="notification-content">
          <div class="notification-message">${notif.message}</div>
          <div class="notification-time">${formatTimeAgo(notif.createdAt)}</div>
        </div>
      </div>
    </div>
  `).join('');
}

// Handle notification click
async function handleNotificationClick(notificationId, issueId) {
  // Mark as read
  await markNotificationAsRead(notificationId);
  
  // Close dropdown
  const dropdown = document.getElementById('notificationDropdown');
  if (dropdown) {
    dropdown.classList.remove('show');
  }
  
  // Navigate to issue if available
  if (issueId) {
    window.location.href = `/issue-details.html?id=${issueId}`;
  }
  
  // Update UI
  await updateNotificationUI();
}

// Update notification bell UI
async function updateNotificationUI() {
  const count = await getUnreadNotificationCount();
  unreadNotificationCount = count;
  
  const badge = document.getElementById('notificationBadge');
  const bell = document.getElementById('notificationBell');
  
  if (badge) {
    if (count > 0) {
      badge.textContent = count > 99 ? '99+' : count;
      badge.style.display = 'flex';
    } else {
      badge.style.display = 'none';
    }
  }
  
  if (bell) {
    if (count > 0) {
      bell.classList.add('has-unread');
    } else {
      bell.classList.remove('has-unread');
    }
  }
}

// Get notification icon based on type
function getNotificationIcon(type) {
  const icons = {
    'ISSUE_STATUS_CHANGED': '📋',
    'NEW_COMMENT': '💬',
    'ISSUE_ASSIGNED': '👷',
    'ISSUE_RESOLVED': '✅',
    'GENERAL': '📢'
  };
  return icons[type] || '📢';
}

// Format time ago
function formatTimeAgo(dateString) {
  const date = new Date(dateString);
  const now = new Date();
  const seconds = Math.floor((now - date) / 1000);
  
  if (seconds < 60) return 'Just now';
  if (seconds < 3600) return `${Math.floor(seconds / 60)} minutes ago`;
  if (seconds < 86400) return `${Math.floor(seconds / 3600)} hours ago`;
  if (seconds < 604800) return `${Math.floor(seconds / 86400)} days ago`;
  return formatDate(dateString);
}

// Start polling for notifications
function startNotificationPolling(intervalMs = 30000) {
  // Update immediately
  updateNotificationUI();
  
  // Then poll every intervalMs
  if (notificationPollInterval) {
    clearInterval(notificationPollInterval);
  }
  
  notificationPollInterval = setInterval(async () => {
    await updateNotificationUI();
  }, intervalMs);
}

// Stop polling for notifications
function stopNotificationPolling() {
  if (notificationPollInterval) {
    clearInterval(notificationPollInterval);
    notificationPollInterval = null;
  }
}

// Close notification dropdown when clicking outside
document.addEventListener('click', (event) => {
  const dropdown = document.getElementById('notificationDropdown');
  const bellContainer = document.querySelector('.notification-bell-container');
  
  if (dropdown && bellContainer) {
    if (!bellContainer.contains(event.target)) {
      dropdown.classList.remove('show');
    }
  }
});

// ============================================
// UTILITY FUNCTIONS
// ============================================

function calculateDistance(lat1, lon1, lat2, lon2) {
  const R = 6371; // Earth's radius in km
  const dLat = (lat2 - lat1) * Math.PI / 180;
  const dLon = (lon2 - lon1) * Math.PI / 180;
  const a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
    Math.sin(dLon / 2) * Math.sin(dLon / 2);
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  return R * c;
}

function formatDate(dateString) {
  const date = new Date(dateString);
  return date.toLocaleDateString() + " " + date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

function getStatusColor(status) {
  const colors = {
    'RECEIVED': '#3b82f6',
    'IN_PROGRESS': '#f59e0b',
    'RESOLVED': '#10b981',
    'CLOSED': '#6b7280'
  };
  return colors[status] || '#6b7280';
}

function getCategoryLabel(category) {
  return category.replace(/_/g, ' ').replace(/\b\w/g, l => l.toUpperCase());
}

// Initialize user on page load
document.addEventListener('DOMContentLoaded', async () => {
  currentUser = await getCurrentUser();
  const savedLocation = localStorage.getItem("userLocation");
  if (savedLocation) {
    userLocation = JSON.parse(savedLocation);
  }
  
  // Start notification polling if user is logged in
  if (currentUser) {
    startNotificationPolling(30000); // Poll every 30 seconds
  }
});
