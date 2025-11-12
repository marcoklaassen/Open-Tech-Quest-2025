// script.js
const inputSection = document.getElementById('input-section');
const dataDisplaySection = document.getElementById('data-display-section');
const errorMessage = document.getElementById('error-message');
const teamIdInput = document.getElementById('teamIdInput');

// Function to retrieve and display data from API
async function displayTeamData() {
    const rawInput = teamIdInput.value.trim();
    
    // 1. Validation
    const teamNumber = parseInt(rawInput, 10);
    
    if (isNaN(teamNumber) || teamNumber < 1 || teamNumber > 50) {
        errorMessage.textContent = 'Please enter a valid Team Number between 1 and 50.';
        return;
    }
    
    // Reset error message
    errorMessage.textContent = '';
    
    // Show loading state (optional - you could add a loading spinner here)
    
    try {
        // 2. Fetch data from API
        const response = await fetch(`/api/team/${teamNumber}`);
        
        if (!response.ok) {
            if (response.status === 404) {
                errorMessage.textContent = `Team credentials not found for Team Number ${teamNumber}.`;
            } else {
                errorMessage.textContent = `Error retrieving data for Team Number ${teamNumber}.`;
            }
            return;
        }
        
        const data = await response.json();
        
        // 3. Display data and switch view
        document.getElementById('data-title').textContent = `Access Details for Team ${teamNumber} 🔑`;
        document.getElementById('display-url').textContent = data.url;
        document.getElementById('display-username').textContent = data.username;
        document.getElementById('display-password').textContent = data.password;
        
        // Switch views
        inputSection.classList.add('hidden');
        dataDisplaySection.classList.remove('hidden');
        
    } catch (error) {
        console.error('Error fetching team data:', error);
        errorMessage.textContent = `Error retrieving data for Team Number ${teamNumber}. Please try again.`;
    }
}

// Function to copy the password
function copyPassword() {
    const password = document.getElementById('display-password').textContent;
    navigator.clipboard.writeText(password).then(function() {
        alert('Password copied to clipboard!');
    }, function(err) {
        console.error('Copy failed: ', err);
    });
}

