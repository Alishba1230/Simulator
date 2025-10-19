document.getElementById('simulationForm').addEventListener('submit', function(e) {
    e.preventDefault();
    const formData = new FormData(this);
    const data = {
        numTrucks: formData.get('numTrucks'),
        numLoaders: formData.get('numLoaders'),
        numScales: formData.get('numScales'),
        stopTime: formData.get('stopTime'),
        initialState: formData.get('initialState'),
        loaderQueue: formData.get('loaderQueue'),
        scaleQueue: formData.get('scaleQueue'),
        loader: formData.get('loader'),
        scale: formData.get('scale'),
        travel: formData.get('travel')
    };
    console.log('Sending data:', data);
    fetch('http://localhost:8000/', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: new URLSearchParams(data).toString()
    })
    .then(response => {
        if (!response.ok) throw new Error(`HTTP error! Status: ${response.status}`);
        return response.json();
    })
    .then(data => {
        console.log('Received response:', data);
        // Render Time Table
        const timeTable = document.getElementById('timeTable');
        timeTable.innerHTML = `
            <table>
                <tr>
                    <th>Truck</th>
                    <th>Random Digit (Loading)</th>
                    <th>Loading Time (min)</th>
                    <th>Random Digit (Weighing)</th>
                    <th>Weighing Time (min)</th>
                    <th>Random Digit (Travel)</th>
                    <th>Travel Time (min)</th>
                </tr>
                ${data.timeTable.map(row => `
                    <tr>
                        <td>${row.truck}</td>
                        <td>${row.loadDigit}</td>
                        <td>${row.loadTime}</td>
                        <td>${row.weighDigit}</td>
                        <td>${row.weighTime}</td>
                        <td>${row.travelDigit}</td>
                        <td>${row.travelTime}</td>
                    </tr>
                `).join('')}
            </table>
        `;
        // Render Simulation Table
        const simulationTable = document.getElementById('simulationTable');
        simulationTable.innerHTML = `
            <table>
                <tr>
                    <th>CT</th>
                    <th>State</th>
                    <th>Loader Queue</th>
                    <th>Scale Queue</th>
                    <th>Loader</th>
                    <th>Scale</th>
                    <th>Travel</th>
                    <th>Future Event List</th>
                    <th>BL</th>
                    <th>BS</th>
                </tr>
                ${data.simulationTable.map(row => `
                    <tr>
                        <td>${row.ct}</td>
                        <td>${row.state}</td>
                        <td>${row.loaderQueue}</td>
                        <td>${row.scaleQueue}</td>
                        <td>${row.loader}</td>
                        <td>${row.scale}</td>
                        <td>${row.travel}</td>
                        <td>${row.fel}</td>
                        <td>${row.bl}</td>
                        <td>${row.bs}</td>
                    </tr>
                `).join('')}
            </table>
        `;
        // Render Utilization
        const utilization = document.getElementById('utilization');
        utilization.innerHTML = `
            <p><strong>Total Simulation Time:</strong> ${data.utilization.totalTime} minutes</p>
            <p><strong>Loader Busy Time:</strong> ${data.utilization.loaderBusyTime} loader-minutes</p>
            <p><strong>Scale Busy Time:</strong> ${data.utilization.scaleBusyTime} minutes</p>
            <p><strong>Loader Utilization:</strong> ${data.utilization.loaderUtilization.toFixed(2)}%</p>
            <p><strong>Scale Utilization:</strong> ${data.utilization.scaleUtilization.toFixed(2)}%</p>
        `;
    })
    .catch(error => {
        console.error('Fetch error:', error);
        document.getElementById('output').innerHTML = `<p class="error">Failed to fetch: ${error.message}</p>`;
    });
});