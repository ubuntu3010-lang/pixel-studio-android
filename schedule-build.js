const fs = require('fs');
const vm = require('vm');
const plan = {};
vm.runInNewContext(fs.readFileSync('assets/planning.js','utf8'), plan);
const data = plan.compilePlan();
fs.writeFileSync('assets/transitions.json', JSON.stringify(data.events));
fs.writeFileSync('assets/lessons.json', JSON.stringify(data.subjects));
