resource "azurerm_resource_group" "staging" {
  name     = var.resource_group_name
  location = var.location
  tags     = { project = "skillgap", environment = "staging" }
}

resource "azurerm_virtual_network" "staging" {
  name                = "vnet-skillgap-staging"
  location            = azurerm_resource_group.staging.location
  resource_group_name = azurerm_resource_group.staging.name
  address_space       = ["10.30.0.0/16"]
}

resource "azurerm_subnet" "staging" {
  name                 = "staging"
  resource_group_name  = azurerm_resource_group.staging.name
  virtual_network_name = azurerm_virtual_network.staging.name
  address_prefixes     = ["10.30.1.0/24"]
}

resource "azurerm_public_ip" "staging" {
  name                = "pip-skillgap-staging"
  location            = azurerm_resource_group.staging.location
  resource_group_name = azurerm_resource_group.staging.name
  allocation_method   = "Static"
  sku                 = "Standard"
}

resource "azurerm_network_security_group" "staging" {
  name                = "nsg-skillgap-staging"
  location            = azurerm_resource_group.staging.location
  resource_group_name = azurerm_resource_group.staging.name

  security_rule {
    name                       = "ci-runner-ssh"
    priority                   = 110
    direction                  = "Inbound"
    access                     = "Allow"
    protocol                   = "Tcp"
    source_port_range          = "*"
    destination_port_range     = "22"
    source_address_prefix      = var.ci_runner_cidr
    destination_address_prefix = "*"
  }

  security_rule {
    name                       = "admin-ssh"
    priority                   = 100
    direction                  = "Inbound"
    access                     = "Allow"
    protocol                   = "Tcp"
    source_port_range          = "*"
    destination_port_range     = "22"
    source_address_prefix      = var.admin_cidr
    destination_address_prefix = "*"
  }
}

resource "azurerm_network_interface" "staging" {
  name                = "nic-skillgap-staging"
  location            = azurerm_resource_group.staging.location
  resource_group_name = azurerm_resource_group.staging.name

  ip_configuration {
    name                          = "primary"
    subnet_id                     = azurerm_subnet.staging.id
    private_ip_address_allocation = "Dynamic"
    public_ip_address_id          = azurerm_public_ip.staging.id
  }
}

resource "azurerm_network_interface_security_group_association" "staging" {
  network_interface_id      = azurerm_network_interface.staging.id
  network_security_group_id = azurerm_network_security_group.staging.id
}

resource "azurerm_linux_virtual_machine" "staging" {
  name                            = var.vm_name
  location                        = azurerm_resource_group.staging.location
  resource_group_name             = azurerm_resource_group.staging.name
  size                            = var.vm_size
  admin_username                  = var.admin_username
  disable_password_authentication = true
  network_interface_ids           = [azurerm_network_interface.staging.id]

  admin_ssh_key {
    username   = var.admin_username
    public_key = var.ssh_public_key
  }

  os_disk {
    caching              = "ReadWrite"
    storage_account_type = "Standard_LRS"
    disk_size_gb         = 64
  }

  source_image_reference {
    publisher = "Canonical"
    offer     = "ubuntu-24_04-lts"
    sku       = "server"
    version   = "latest"
  }
}

resource "azurerm_user_assigned_identity" "staging_power" {
  name                = "id-skillgap-staging-power"
  location            = azurerm_resource_group.staging.location
  resource_group_name = azurerm_resource_group.staging.name
}

resource "azurerm_federated_identity_credential" "staging_power" {
  name                      = "github-main"
  user_assigned_identity_id = azurerm_user_assigned_identity.staging_power.id
  issuer                    = "https://token.actions.githubusercontent.com"
  audience                  = ["api://AzureADTokenExchange"]
  subject                   = "repo:iir26-S1@338206866/devops-2026-g1-projet-group-5@1437237254:ref:refs/heads/main"
}

resource "azurerm_role_definition" "staging_power" {
  name        = "SkillGap Staging VM Power"
  scope       = azurerm_resource_group.staging.id
  description = "Read, start and deallocate the SkillGap staging VM."

  permissions {
    actions = [
      "Microsoft.Compute/virtualMachines/read",
      "Microsoft.Compute/virtualMachines/instanceView/read",
      "Microsoft.Compute/virtualMachines/start/action",
      "Microsoft.Compute/virtualMachines/deallocate/action",
    ]
  }

  assignable_scopes = [azurerm_resource_group.staging.id]
}

resource "azurerm_role_assignment" "staging_power" {
  scope              = azurerm_linux_virtual_machine.staging.id
  role_definition_id = azurerm_role_definition.staging_power.role_definition_resource_id
  principal_id       = azurerm_user_assigned_identity.staging_power.principal_id
  principal_type     = "ServicePrincipal"
}

resource "azurerm_federated_identity_credential" "staging_deploy" {
  name                      = "github-staging-environment"
  user_assigned_identity_id = azurerm_user_assigned_identity.staging_power.id
  issuer                    = "https://token.actions.githubusercontent.com"
  audience                  = ["api://AzureADTokenExchange"]
  subject                   = "repo:iir26-S1@338206866/devops-2026-g1-projet-group-5@1437237254:environment:staging"
}
