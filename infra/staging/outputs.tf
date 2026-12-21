output "public_ip" {
  value = azurerm_public_ip.staging.ip_address
}

output "resource_group_name" {
  value = azurerm_resource_group.staging.name
}

output "vm_name" {
  value = azurerm_linux_virtual_machine.staging.name
}

output "staging_power_client_id" {
  value = azurerm_user_assigned_identity.staging_power.client_id
}
